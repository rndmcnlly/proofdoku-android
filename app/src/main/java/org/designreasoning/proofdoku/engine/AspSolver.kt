package org.designreasoning.proofdoku.engine

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

data class AspSolveResult(
    val resultStatus: String, // "SATISFIABLE", "UNSATISFIABLE", "OPTIMUM FOUND", "ERROR"
    val witnesses: List<List<String>>,
    val modelsCount: Int,
    val totalTimeMs: Double,
    val solverBanner: String,
    val rawProgram: String,
    val optimalCost: Int? = null,
    val errorMessage: String? = null
)

data class AtomIndexSpec(
    val predicate: String,
    val arity: Int,
    val assumeFalseWhenAbsent: Boolean
)

enum class ClingoEngineStatus {
    INITIALIZING,
    READY,
    ERROR
}

interface AspSolver {
    val status: StateFlow<ClingoEngineStatus>
    val versionBanner: StateFlow<String>
    suspend fun solveIncremental(
        sessionKey: String,
        baseProgram: String,
        args: List<String>,
        indexSpecs: List<AtomIndexSpec>,
        activeAtoms: List<String>,
        lastWitnessOnly: Boolean = true,
        optimalOnly: Boolean = false
    ): AspSolveResult
}

class ClingoWebViewAspSolver(context: Context) : AspSolver {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val requestCounter = AtomicLong(1L)
    private val pendingRequests = ConcurrentHashMap<String, CompletableDeferred<Pair<String, String>>>()
    private val readyDeferred = CompletableDeferred<Unit>()
    private val solveMutex = Mutex()

    private val _status = MutableStateFlow(ClingoEngineStatus.INITIALIZING)
    override val status: StateFlow<ClingoEngineStatus> = _status.asStateFlow()

    private val _versionBanner = MutableStateFlow("Clingo 6.0.0 (Initializing WASM...)")
    override val versionBanner: StateFlow<String> = _versionBanner.asStateFlow()

    private var webView: WebView? = null

    private val assetCache = ConcurrentHashMap<String, CompletableDeferred<ByteArray>>()

    init {
        prefetchLzmaAsset("clingo/clingo.js")
        prefetchLzmaAsset("clingo/clingo.wasm")
        mainHandler.post { initWebView() }
    }

    private fun prefetchLzmaAsset(logicalPath: String) {
        val deferred = CompletableDeferred<ByteArray>()
        assetCache[logicalPath] = deferred
        Thread {
            try {
                val bytes = appContext.assets.open("$logicalPath.lzma").use { LzmaDecoder.decode(it) }
                deferred.complete(bytes)
            } catch (e: Throwable) {
                deferred.completeExceptionally(e)
            }
        }.start()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun initWebView() {
        val wv = WebView(appContext)
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = false
            allowFileAccess = false
            allowContentAccess = false
            cacheMode = WebSettings.LOAD_NO_CACHE
            blockNetworkLoads = true
        }
        wv.addJavascriptInterface(JsBridge(), "ClingoBridge")
        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val url = request?.url?.toString() ?: return null
                val prefix = "https://clingo.local/assets/"
                if (!url.startsWith(prefix)) {
                    return WebResourceResponse("text/plain", "utf-8", 403, "Forbidden", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                }
                val assetPath = url.removePrefix(prefix).substringBefore('?')
                val mime = when {
                    assetPath.endsWith(".html") -> "text/html"
                    assetPath.endsWith(".js") -> "application/javascript"
                    assetPath.endsWith(".wasm") -> "application/wasm"
                    else -> "application/octet-stream"
                }
                return try {
                    val prefetched = assetCache.remove(assetPath)
                    if (prefetched != null) {
                        val bytes = kotlinx.coroutines.runBlocking { prefetched.await() }
                        return WebResourceResponse(mime, "utf-8", ByteArrayInputStream(bytes))
                    }
                    val lzmaStream = runCatching { appContext.assets.open("$assetPath.lzma") }.getOrNull()
                    if (lzmaStream != null) {
                        val decoded = lzmaStream.use { LzmaDecoder.decode(it) }
                        WebResourceResponse(mime, "utf-8", ByteArrayInputStream(decoded))
                    } else {
                        val stream = appContext.assets.open(assetPath)
                        WebResourceResponse(mime, "utf-8", stream)
                    }
                } catch (_: Exception) {
                    WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                }
            }
        }
        wv.loadUrl("https://clingo.local/assets/clingo/clingo_bridge.html")
        webView = wv
    }

    override suspend fun solveIncremental(
        sessionKey: String,
        baseProgram: String,
        args: List<String>,
        indexSpecs: List<AtomIndexSpec>,
        activeAtoms: List<String>,
        lastWitnessOnly: Boolean,
        optimalOnly: Boolean
    ): AspSolveResult = solveMutex.withLock {
        val ready = withTimeoutOrNull(15_000L) { readyDeferred.await() }
        if (ready == null || _status.value == ClingoEngineStatus.ERROR) {
            return@withLock AspSolveResult(
                resultStatus = "ERROR",
                witnesses = emptyList(),
                modelsCount = 0,
                totalTimeMs = 0.0,
                solverBanner = _versionBanner.value,
                rawProgram = baseProgram,
                errorMessage = "Clingo 6 WASM engine did not initialize in time."
            )
        }

        val reqId = "inc_${requestCounter.getAndIncrement()}"
        val deferred = CompletableDeferred<Pair<String, String>>()
        pendingRequests[reqId] = deferred

        val argsJson = JSONArray(args).toString()
        val specsJson = JSONArray().apply {
            for (spec in indexSpecs) {
                put(
                    JSONObject().apply {
                        put("predicate", spec.predicate)
                        put("arity", spec.arity)
                        put("assumeFalse", spec.assumeFalseWhenAbsent)
                    }
                )
            }
        }.toString()
        val atomsJson = JSONArray(activeAtoms).toString()

        val jsCall = buildString {
            append("window.solveIncremental(")
            append(JSONObject.quote(reqId)).append(", ")
            append(JSONObject.quote(sessionKey)).append(", ")
            append(JSONObject.quote(baseProgram)).append(", ")
            append(JSONObject.quote(argsJson)).append(", ")
            append(JSONObject.quote(specsJson)).append(", ")
            append(JSONObject.quote(atomsJson)).append(", ")
            append(lastWitnessOnly).append(", ")
            append(optimalOnly)
            append(");")
        }
        mainHandler.post {
            webView?.evaluateJavascript(jsCall, null)
        }

        val response = withTimeoutOrNull(15_000L) { deferred.await() }
        pendingRequests.remove(reqId)

        if (response == null) {
            return@withLock AspSolveResult(
                resultStatus = "ERROR",
                witnesses = emptyList(),
                modelsCount = 0,
                totalTimeMs = 0.0,
                solverBanner = _versionBanner.value,
                rawProgram = baseProgram,
                errorMessage = "Clingo 6 incremental solver timed out."
            )
        }

        val (stdout, stderr) = response
        return@withLock parseClingoJsonOutput(stdout, stderr, baseProgram)
    }

    private fun parseClingoJsonOutput(stdout: String, stderr: String, program: String): AspSolveResult {
        val trimmed = stdout.trim()
        val jsonStart = trimmed.indexOf('{')
        if (jsonStart == -1) {
            return AspSolveResult(
                resultStatus = "ERROR",
                witnesses = emptyList(),
                modelsCount = 0,
                totalTimeMs = 0.0,
                solverBanner = _versionBanner.value,
                rawProgram = program,
                errorMessage = stderr.ifBlank { "Unexpected Clingo output: $trimmed" }
            )
        }
        return try {
            val root = JSONObject(trimmed.substring(jsonStart))
            val result = root.optString("Result", "UNKNOWN")
            val solver = root.optString("Solver", _versionBanner.value)
            val errField = root.optString("Error", "")
            val modelsObj = root.optJSONObject("Models")
            val modelsNum = modelsObj?.optInt("Number", 0) ?: 0
            val timeObj = root.optJSONObject("Time")
            val totalMs = (timeObj?.optDouble("Total", 0.0) ?: 0.0) * 1000.0

            val witnesses = mutableListOf<List<String>>()
            var optimalCost: Int? = null
            val calls = root.optJSONArray("Call")
            if (calls != null && calls.length() > 0) {
                val firstCall = calls.getJSONObject(0)
                val wArray = firstCall.optJSONArray("Witnesses")
                if (wArray != null) {
                    for (i in 0 until wArray.length()) {
                        val wObj = wArray.getJSONObject(i)
                        val valArr = wObj.optJSONArray("Value")
                        val atoms = mutableListOf<String>()
                        if (valArr != null) {
                            for (j in 0 until valArr.length()) {
                                atoms.add(valArr.getString(j))
                            }
                        }
                        val costsArr = wObj.optJSONArray("Costs")
                        if (costsArr != null && costsArr.length() > 0) {
                            optimalCost = costsArr.getInt(0)
                        }
                        witnesses.add(atoms)
                    }
                }
            }

            AspSolveResult(
                resultStatus = result,
                witnesses = witnesses,
                modelsCount = modelsNum,
                totalTimeMs = totalMs,
                solverBanner = solver,
                rawProgram = program,
                optimalCost = optimalCost,
                errorMessage = errField.ifBlank { stderr }.takeIf { it.isNotBlank() && (result == "ERROR" || result == "UNKNOWN") }
            )
        } catch (e: Exception) {
            AspSolveResult(
                resultStatus = "ERROR",
                witnesses = emptyList(),
                modelsCount = 0,
                totalTimeMs = 0.0,
                solverBanner = _versionBanner.value,
                rawProgram = program,
                errorMessage = "Failed to parse Clingo 6 output: ${e.message}"
            )
        }
    }

    private inner class JsBridge {
        @JavascriptInterface
        fun onReady(version: String) {
            _versionBanner.value = "${version.ifBlank { "clingo version 6.0.0" }} (incremental)"
            _status.value = ClingoEngineStatus.READY
            readyDeferred.complete(Unit)
        }

        @JavascriptInterface
        fun onInitError(error: String) {
            _versionBanner.value = "Clingo init error"
            _status.value = ClingoEngineStatus.ERROR
            readyDeferred.complete(Unit)
        }

        @JavascriptInterface
        fun onResult(requestId: String, stdout: String, stderr: String) {
            pendingRequests.remove(requestId)?.complete(stdout to stderr)
        }
    }
}
