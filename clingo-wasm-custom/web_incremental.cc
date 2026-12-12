#include <clingo/app.h>
#include <clingo/base.h>
#include <clingo/control.h>
#include <clingo/core.h>
#include <clingo/ground.h>
#include <clingo/model.h>
#include <clingo/solve.h>
#include <clingo/symbol.h>
#include <emscripten.h>
#include <emscripten/bind.h>

#include <algorithm>
#include <chrono>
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
                    snprintf(buf, sizeof(buf), "\\u%04x", c);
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

} // namespace

auto run(std::string input, std::vector<std::string> const &args) -> int {
    static clingo_application_t app = {
        nullptr,
        nullptr,
        nullptr,
        [](clingo_control_t *control, [[maybe_unused]] clingo_string_t const *files,
           [[maybe_unused]] size_t files_size, void *data) -> bool {
            auto &str = *static_cast<std::string *>(data);
            return clingo_control_parse_string(control, str.data(), str.size()) &&
                   clingo_control_main(control);
        },
        nullptr,
        nullptr,
        nullptr,
    };
    int code = 1;
    clingo_lib_t *lib = nullptr;
    auto c_args = std::vector<clingo_string_t>(args.size());
    std::ranges::transform(args, c_args.begin(),
                           [](auto const &str) { return clingo_string_t{str.data(), str.size()}; });
    if (clingo_lib_new(clingo_lib_flags_slotted | clingo_lib_flags_fast_release, clingo_log_level_info,
                       nullptr, nullptr, MESSAGE_LIMIT, &lib)) {
        clingo_main(lib, c_args.data(), c_args.size(), &app, static_cast<void *>(&input), &code);
    }
    clingo_lib_release(lib);
    return code;
}

auto run_default(std::vector<std::string> const &args) -> int {
    int code = 1;
    clingo_lib_t *lib = nullptr;
    auto c_args = std::vector<clingo_string_t>(args.size());
    std::ranges::transform(args, c_args.begin(),
                           [](auto const &str) { return clingo_string_t{str.data(), str.size()}; });
    if (clingo_lib_new(clingo_lib_flags_slotted | clingo_lib_flags_fast_release, clingo_log_level_info,
                       nullptr, nullptr, MESSAGE_LIMIT, &lib)) {
        clingo_main(lib, c_args.data(), c_args.size(), nullptr, nullptr, &code);
    }
    clingo_lib_release(lib);
    return code;
}

//! Persistent grounded Clingo 6 session supporting multi-shot solving with solver assumptions
//! over `#external` atoms without re-parsing or re-grounding the logic program.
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

    std::vector<std::string> indexExternalAtoms(std::string const &predicate, int arity) {
        std::vector<std::string> names;
        if (!isValid()) {
            if (lastError_.empty()) lastError_ = "IncrementalSession is not initialized.";
            return names;
        }
        clingo_base_t const *base = nullptr;
        if (!clingo_control_base(control_, &base) || base == nullptr) {
            lastError_ = capture_clingo_error();
            return names;
        }
        clingo_signature_t sig{predicate.data(), predicate.size(), static_cast<size_t>(arity), true};
        clingo_atom_base_t const *atoms = nullptr;
        bool found = false;
        if (!clingo_base_atoms_find(base, &sig, &atoms, &found)) {
            lastError_ = capture_clingo_error();
            return names;
        }
        if (!found || atoms == nullptr) {
            return names;
        }
        size_t count = 0;
        if (!clingo_atom_base_size(atoms, &count)) {
            lastError_ = capture_clingo_error();
            return names;
        }
        names.reserve(count);
        for (size_t i = 0; i < count; ++i) {
            clingo_symbol_t sym{};
            clingo_literal_t lit = 0;
            if (!clingo_atom_base_symbol(atoms, i, &sym) || !clingo_atom_base_literal(atoms, i, &lit)) {
                lastError_ = capture_clingo_error();
                return names;
            }
            clingo_string_builder_clear(builder_);
            if (!clingo_symbol_to_string(sym, builder_)) {
                lastError_ = capture_clingo_error();
                return names;
            }
            clingo_string_t str{nullptr, 0};
            if (!clingo_string_builder_string(builder_, &str)) {
                lastError_ = capture_clingo_error();
                return names;
            }
            std::string name(str.data, str.size);
            if (externalLiterals_.find(name) == externalLiterals_.end()) {
                orderedExternals_.emplace_back(name, lit);
            }
            externalLiterals_[name] = lit;
            names.push_back(std::move(name));
        }
        return names;
    }

    void clearIndexedExternals() {
        externalLiterals_.clear();
        orderedExternals_.clear();
    }

    std::string solveWithAssumptions(std::vector<std::string> const &activeExternals,
                                     bool lastWitnessOnly) {
        if (!isValid()) {
            return make_error_json("IncrementalSession is closed.");
        }
        auto start = std::chrono::steady_clock::now();

        std::unordered_set<std::string> activeSet(activeExternals.begin(), activeExternals.end());
        std::vector<clingo_literal_t> assumptions;
        assumptions.reserve(orderedExternals_.size());
        for (auto const &entry : orderedExternals_) {
            if (activeSet.find(entry.first) != activeSet.end()) {
                assumptions.push_back(entry.second);
            } else {
                assumptions.push_back(-entry.second);
            }
        }

        clingo_solve_handle_t *handle = nullptr;
        if (!clingo_control_solve(control_, clingo_solve_mode_yield, assumptions.data(),
                                  assumptions.size(), nullptr, nullptr, &handle)) {
            lastError_ = capture_clingo_error();
            return make_error_json(lastError_);
        }

        std::vector<std::vector<std::string>> witnesses;
        int modelsFound = 0;
        bool ok = true;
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
            ++modelsFound;
            std::vector<std::string> symbols;
            SymbolCollectContext ctx{builder_, &symbols};
            if (!clingo_model_symbols(model, clingo_show_type_shown, collect_symbol_callback, &ctx)) {
                lastError_ = capture_clingo_error();
                ok = false;
                break;
            }
            if (lastWitnessOnly) {
                if (witnesses.empty()) {
                    witnesses.push_back(std::move(symbols));
                } else {
                    witnesses[0] = std::move(symbols);
                }
            } else {
                witnesses.push_back(std::move(symbols));
            }
        }

        clingo_solve_result_bitset_t solveResult = clingo_solve_result_empty;
        if (ok && !clingo_solve_handle_get(handle, &solveResult)) {
            lastError_ = capture_clingo_error();
            ok = false;
        }
        clingo_solve_handle_close(handle);

        if (!ok) {
            return make_error_json(lastError_);
        }

        auto end = std::chrono::steady_clock::now();
        double elapsedSeconds = std::chrono::duration<double>(end - start).count();

        std::string status = "UNKNOWN";
        if ((solveResult & clingo_solve_result_satisfiable) != 0) {
            status = "SATISFIABLE";
        } else if ((solveResult & clingo_solve_result_unsatisfiable) != 0) {
            status = "UNSATISFIABLE";
        }

        std::ostringstream oss;
        oss << "{\"Solver\":\"clingo version 6.0.0 (incremental)\",\"Result\":\"" << status
            << "\",\"Models\":{\"Number\":" << modelsFound << "},\"Call\":[{\"Witnesses\":[";
        for (size_t wi = 0; wi < witnesses.size(); ++wi) {
            if (wi > 0) oss << ",";
            oss << "{\"Value\":[";
            auto const &atoms = witnesses[wi];
            for (size_t ai = 0; ai < atoms.size(); ++ai) {
                if (ai > 0) oss << ",";
                oss << "\"" << json_escape(atoms[ai]) << "\"";
            }
            oss << "]}";
        }
        oss << "]}],\"Time\":{\"Total\":" << elapsedSeconds << "}}";
        return oss.str();
    }

    std::string lastError() const {
        return lastError_;
    }

    void close() {
        externalLiterals_.clear();
        orderedExternals_.clear();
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
    std::string make_error_json(std::string const &msg) const {
        std::ostringstream oss;
        oss << "{\"Solver\":\"clingo version 6.0.0 (incremental)\",\"Result\":\"ERROR\","
            << "\"Error\":\"" << json_escape(msg) << "\",\"Models\":{\"Number\":0},\"Call\":[],"
            << "\"Time\":{\"Total\":0.0}}";
        return oss.str();
    }

    clingo_lib_t *lib_ = nullptr;
    clingo_control_t *control_ = nullptr;
    clingo_string_builder_t *builder_ = nullptr;
    std::unordered_map<std::string, clingo_literal_t> externalLiterals_;
    std::vector<std::pair<std::string, clingo_literal_t>> orderedExternals_;
    std::string lastError_;
};

EMSCRIPTEN_BINDINGS(module) {
    using namespace emscripten;
    function("run", &run);
    function("run_default", &run_default);
    register_vector<std::string>("StringVec");
    class_<IncrementalSession>("IncrementalSession")
        .constructor<std::vector<std::string> const &>()
        .function("isValid", &IncrementalSession::isValid)
        .function("parseString", &IncrementalSession::parseString)
        .function("groundBase", &IncrementalSession::groundBase)
        .function("indexExternalAtoms", &IncrementalSession::indexExternalAtoms)
        .function("clearIndexedExternals", &IncrementalSession::clearIndexedExternals)
        .function("solveWithAssumptions", &IncrementalSession::solveWithAssumptions)
        .function("lastError", &IncrementalSession::lastError)
        .function("close", &IncrementalSession::close);
}
