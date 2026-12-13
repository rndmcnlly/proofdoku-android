#include <clingo/base.h>
#include <clingo/control.h>
#include <clingo/core.h>
#include <clingo/ground.h>
#include <clingo/model.h>
#include <clingo/solve.h>
#include <clingo/symbol.h>
#include <emscripten.h>
#include <emscripten/bind.h>

#include <chrono>
#include <cstdint>
#include <cstdio>
#include <sstream>
#include <string>
#include <unordered_map>
#include <unordered_set>
#include <vector>

static constexpr size_t MESSAGE_LIMIT = 25;

namespace {

std::string json_escape(std::string const &s) {
    std::string out;
    out.reserve(s.size() + 4);
    for (unsigned char c : s) {
        switch (c) {
            case '"': out += "\\\""; break;
            case '\\': out += "\\\\"; break;
            case '\b': out += "\\b"; break;
            case '\f': out += "\\f"; break;
            case '\n': out += "\\n"; break;
            case '\r': out += "\\r"; break;
            case '\t': out += "\\t"; break;
            default:
                if (c < 0x20) {
                    char buf[8];
                    std::snprintf(buf, sizeof(buf), "\\u%04x", c);
                    out += buf;
                } else {
                    out.push_back(static_cast<char>(c));
                }
        }
    }
    return out;
}

std::string capture_clingo_error() {
    clingo_result_t code = clingo_result_success;
    clingo_string_t msg{nullptr, 0};
    clingo_get_error(&code, &msg);
    std::string result;
    if (msg.data != nullptr && msg.size > 0) {
        result.assign(msg.data, msg.size);
    } else {
        result = "Clingo C API error (code " + std::to_string(static_cast<int>(code)) + ")";
    }
    clingo_clear_error();
    return result;
}

struct SymbolCollectContext {
    clingo_string_builder_t *builder = nullptr;
    std::vector<std::string> *out = nullptr;
};

bool collect_symbol_callback(clingo_symbol_t const *symbols, size_t symbols_size, void *data) {
    auto *ctx = static_cast<SymbolCollectContext *>(data);
    for (size_t i = 0; i < symbols_size; ++i) {
        clingo_string_builder_clear(ctx->builder);
        if (!clingo_symbol_to_string(symbols[i], ctx->builder)) {
            return false;
        }
        clingo_string_t str{nullptr, 0};
        if (!clingo_string_builder_string(ctx->builder, &str)) {
            return false;
        }
        if (str.data != nullptr && str.size > 0) {
            ctx->out->emplace_back(str.data, str.size);
        }
    }
    return true;
}

struct WitnessRecord {
    std::vector<std::string> atoms;
    std::vector<int64_t> costs;
};

struct IndexedAtom {
    std::string name;
    clingo_literal_t literal;
    bool assumeFalseWhenAbsent;
};

} // namespace

std::string clingoVersion() {
    int major = 0, minor = 0, revision = 0;
    clingo_version(&major, &minor, &revision);
    return "clingo version " + std::to_string(major) + "." + std::to_string(minor) + "." +
           std::to_string(revision);
}

//! Persistent grounded Clingo 6 session supporting multi-shot solving with solver assumptions
//! without re-parsing or re-grounding the logic program.
class IncrementalSession {
public:
    explicit IncrementalSession(std::vector<std::string> const &args) {
        if (!clingo_string_builder_new(&builder_)) {
            lastError_ = capture_clingo_error();
            return;
        }
        if (!clingo_lib_new(clingo_lib_flags_slotted | clingo_lib_flags_fast_release,
                            clingo_log_level_warn, nullptr, nullptr, MESSAGE_LIMIT, &lib_)) {
            lastError_ = capture_clingo_error();
            close();
            return;
        }
        std::vector<clingo_string_t> c_args;
        c_args.reserve(args.size());
        for (auto const &arg : args) {
            c_args.push_back(clingo_string_t{arg.data(), arg.size()});
        }
        if (!clingo_control_new(lib_, c_args.data(), c_args.size(), &control_)) {
            lastError_ = capture_clingo_error();
            close();
            return;
        }
    }

    ~IncrementalSession() {
        close();
    }

    IncrementalSession(IncrementalSession const &) = delete;
    IncrementalSession &operator=(IncrementalSession const &) = delete;

    bool isValid() const {
        return lib_ != nullptr && control_ != nullptr && builder_ != nullptr;
    }

    bool parseString(std::string const &program) {
        if (!isValid()) {
            if (lastError_.empty()) lastError_ = "IncrementalSession is not initialized.";
            return false;
        }
        if (!clingo_control_parse_string(control_, program.data(), program.size())) {
            lastError_ = capture_clingo_error();
            return false;
        }
        return true;
    }

    bool groundBase() {
        if (!isValid()) {
            if (lastError_.empty()) lastError_ = "IncrementalSession is not initialized.";
            return false;
        }
        clingo_part_t base_part{"base", 4, nullptr, 0};
        if (!clingo_control_ground(control_, &base_part, 1, nullptr, nullptr)) {
            lastError_ = capture_clingo_error();
            return false;
        }
        return true;
    }

    int indexAtoms(std::string const &predicate, int arity, bool assumeFalseWhenAbsent) {
        if (!isValid()) {
            if (lastError_.empty()) lastError_ = "IncrementalSession is not initialized.";
            return -1;
        }
        clingo_base_t const *base = nullptr;
        if (!clingo_control_base(control_, &base) || base == nullptr) {
            lastError_ = capture_clingo_error();
            return -1;
        }
        clingo_signature_t sig{predicate.data(), predicate.size(), static_cast<size_t>(arity), true};
        clingo_atom_base_t const *atoms = nullptr;
        bool found = false;
        if (!clingo_base_atoms_find(base, &sig, &atoms, &found)) {
            lastError_ = capture_clingo_error();
            return -1;
        }
        if (!found || atoms == nullptr) {
            return 0;
        }
        size_t count = 0;
        if (!clingo_atom_base_size(atoms, &count)) {
            lastError_ = capture_clingo_error();
            return -1;
        }
        int added = 0;
        for (size_t i = 0; i < count; ++i) {
            clingo_symbol_t sym{};
            clingo_literal_t lit = 0;
            if (!clingo_atom_base_symbol(atoms, i, &sym) || !clingo_atom_base_literal(atoms, i, &lit)) {
                lastError_ = capture_clingo_error();
                return -1;
            }
            clingo_string_builder_clear(builder_);
            if (!clingo_symbol_to_string(sym, builder_)) {
                lastError_ = capture_clingo_error();
                return -1;
            }
            clingo_string_t str{nullptr, 0};
            if (!clingo_string_builder_string(builder_, &str)) {
                lastError_ = capture_clingo_error();
                return -1;
            }
            std::string name(str.data, str.size);
            auto it = atomIndex_.find(name);
            if (it == atomIndex_.end()) {
                atomIndex_[name] = orderedAtoms_.size();
                orderedAtoms_.push_back(IndexedAtom{std::move(name), lit, assumeFalseWhenAbsent});
                ++added;
            } else {
                orderedAtoms_[it->second].literal = lit;
                orderedAtoms_[it->second].assumeFalseWhenAbsent = assumeFalseWhenAbsent;
            }
        }
        return added;
    }

    void clearIndexedAtoms() {
        atomIndex_.clear();
        orderedAtoms_.clear();
    }

    std::string solveWithAssumptions(std::vector<std::string> const &activeAtoms,
                                     bool lastWitnessOnly,
                                     bool optimalOnly) {
        if (!isValid()) {
            return make_error_json("IncrementalSession is closed.");
        }
        auto start = std::chrono::steady_clock::now();

        std::unordered_set<std::string> activeSet(activeAtoms.begin(), activeAtoms.end());
        std::vector<clingo_literal_t> assumptions;
        assumptions.reserve(activeSet.size() + 64);

        for (auto const &entry : orderedAtoms_) {
            if (activeSet.find(entry.name) != activeSet.end()) {
                assumptions.push_back(entry.literal);
            } else if (entry.assumeFalseWhenAbsent) {
                assumptions.push_back(-entry.literal);
            }
        }

        clingo_solve_handle_t *handle = nullptr;
        clingo_solve_mode_bitset_t mode = lastWitnessOnly ? clingo_solve_mode_default : clingo_solve_mode_yield;
        if (!clingo_control_solve(control_, mode, assumptions.data(),
                                  assumptions.size(), nullptr, nullptr, &handle)) {
            lastError_ = capture_clingo_error();
            return make_error_json(lastError_);
        }

        std::vector<WitnessRecord> witnesses;
        int modelsFound = 0;
        bool optimalityProven = false;
        bool ok = true;
        clingo_solve_result_bitset_t solveResult = clingo_solve_result_empty;

        if (lastWitnessOnly) {
            if (!clingo_solve_handle_get(handle, &solveResult)) {
                lastError_ = capture_clingo_error();
                ok = false;
            } else if ((solveResult & clingo_solve_result_satisfiable) != 0) {
                clingo_model_t const *lastModel = nullptr;
                if (!clingo_solve_handle_last(handle, &lastModel)) {
                    lastError_ = capture_clingo_error();
                    ok = false;
                } else if (lastModel != nullptr) {
                    modelsFound = 1;
                    bool proven = false;
                    if (clingo_model_optimality_proven(lastModel, &proven) && proven) {
                        optimalityProven = true;
                    }
                    WitnessRecord rec;
                    if (!extract_model(lastModel, rec)) {
                        ok = false;
                    } else {
                        witnesses.push_back(std::move(rec));
                    }
                }
            }
        } else {
            while (true) {
                if (!clingo_solve_handle_resume(handle)) {
                    lastError_ = capture_clingo_error();
                    ok = false;
                    break;
                }
                clingo_model_t *model = nullptr;
                if (!clingo_solve_handle_model(handle, &model)) {
                    lastError_ = capture_clingo_error();
                    ok = false;
                    break;
                }
                if (model == nullptr) {
                    break;
                }
                bool proven = false;
                if (clingo_model_optimality_proven(model, &proven) && proven) {
                    optimalityProven = true;
                }
                if (optimalOnly && !proven) {
                    continue;
                }
                ++modelsFound;
                WitnessRecord rec;
                if (!extract_model(model, rec)) {
                    ok = false;
                    break;
                }
                witnesses.push_back(std::move(rec));
            }
            if (ok && !clingo_solve_handle_get(handle, &solveResult)) {
                lastError_ = capture_clingo_error();
                ok = false;
            }
        }

        clingo_solve_handle_close(handle);

        if (!ok) {
            return make_error_json(lastError_);
        }

        auto end = std::chrono::steady_clock::now();
        double elapsedSeconds = std::chrono::duration<double>(end - start).count();

        std::string status = "UNKNOWN";
        if (optimalityProven) {
            status = "OPTIMUM FOUND";
        } else if ((solveResult & clingo_solve_result_satisfiable) != 0) {
            status = "SATISFIABLE";
        } else if ((solveResult & clingo_solve_result_unsatisfiable) != 0) {
            status = "UNSATISFIABLE";
        }

        std::ostringstream oss;
        oss << "{\"Solver\":\"" << json_escape(clingoVersion()) << " (incremental)\",\"Result\":\""
            << status << "\",\"Models\":{\"Number\":" << modelsFound << "},\"Call\":[{\"Witnesses\":[";
        for (size_t wi = 0; wi < witnesses.size(); ++wi) {
            if (wi > 0) oss << ",";
            oss << "{\"Value\":[";
            auto const &atoms = witnesses[wi].atoms;
            for (size_t ai = 0; ai < atoms.size(); ++ai) {
                if (ai > 0) oss << ",";
                oss << "\"" << json_escape(atoms[ai]) << "\"";
            }
            oss << "]";
            if (!witnesses[wi].costs.empty()) {
                oss << ",\"Costs\":[";
                for (size_t ci = 0; ci < witnesses[wi].costs.size(); ++ci) {
                    if (ci > 0) oss << ",";
                    oss << witnesses[wi].costs[ci];
                }
                oss << "]";
            }
            oss << "}";
        }
        oss << "]}],\"Time\":{\"Total\":" << elapsedSeconds << "}}";
        return oss.str();
    }

    std::string lastError() const {
        return lastError_;
    }

    void close() {
        atomIndex_.clear();
        orderedAtoms_.clear();
        if (control_ != nullptr) {
            clingo_control_release(control_);
            control_ = nullptr;
        }
        if (lib_ != nullptr) {
            clingo_lib_release(lib_);
            lib_ = nullptr;
        }
        if (builder_ != nullptr) {
            clingo_string_builder_free(builder_);
            builder_ = nullptr;
        }
    }

private:
    bool extract_model(clingo_model_t const *model, WitnessRecord &out) {
        SymbolCollectContext ctx{builder_, &out.atoms};
        if (!clingo_model_symbols(model, clingo_show_type_shown, collect_symbol_callback, &ctx)) {
            lastError_ = capture_clingo_error();
            return false;
        }
        int64_t const *costs = nullptr;
        size_t costsSize = 0;
        if (clingo_model_cost(model, &costs, &costsSize) && costs != nullptr && costsSize > 0) {
            out.costs.assign(costs, costs + costsSize);
        }
        return true;
    }

    std::string make_error_json(std::string const &msg) const {
        std::ostringstream oss;
        oss << "{\"Solver\":\"" << json_escape(clingoVersion()) << " (incremental)\",\"Result\":\"ERROR\","
            << "\"Error\":\"" << json_escape(msg) << "\",\"Models\":{\"Number\":0},\"Call\":[],"
            << "\"Time\":{\"Total\":0.0}}";
        return oss.str();
    }

    clingo_lib_t *lib_ = nullptr;
    clingo_control_t *control_ = nullptr;
    clingo_string_builder_t *builder_ = nullptr;
    std::unordered_map<std::string, size_t> atomIndex_;
    std::vector<IndexedAtom> orderedAtoms_;
    std::string lastError_;
};

EMSCRIPTEN_BINDINGS(module) {
    using namespace emscripten;
    function("clingoVersion", &clingoVersion);
    register_vector<std::string>("StringVec");
    class_<IncrementalSession>("IncrementalSession")
        .constructor<std::vector<std::string> const &>()
        .function("isValid", &IncrementalSession::isValid)
        .function("parseString", &IncrementalSession::parseString)
        .function("groundBase", &IncrementalSession::groundBase)
        .function("indexAtoms", &IncrementalSession::indexAtoms)
        .function("clearIndexedAtoms", &IncrementalSession::clearIndexedAtoms)
        .function("solveWithAssumptions", &IncrementalSession::solveWithAssumptions)
        .function("lastError", &IncrementalSession::lastError)
        .function("close", &IncrementalSession::close);
}
