package com.hermesandroid.relay.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import org.json.JSONObject
import java.io.ByteArrayInputStream

private val endpointPattern = Regex("[a-z0-9-]+[.][a-z0-9-]+[.]ts[.]net")

@Composable
internal fun SharedBrowserMenu(session: String?, onDraft: (String) -> Boolean) {
    var open by remember(session) { mutableStateOf(false) }
    DropdownMenuItem(text = { Text("Shared browser") }, onClick = { open = true })
    if (!open) return
    Dialog(
        onDismissRequest = { open = false },
        properties = DialogProperties(usePlatformDefaultWidth = false, securePolicy = SecureFlagPolicy.SecureOn),
    ) {
        Surface(Modifier.fillMaxSize()) {
            BrowserPanel(onClose = { open = false }, onDraft = onDraft)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun BrowserPanel(onClose: () -> Unit, onDraft: (String) -> Boolean) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("browser_endpoint", 0) }
    var host by remember { mutableStateOf(prefs.getString("host", null).orEmpty()) }
    var online by remember { mutableStateOf(endpointPattern.matches(host)) }
    var address by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var tabs by remember { mutableStateOf(false) }
    var delegate by remember { mutableStateOf(false) }
    var warning by remember { mutableStateOf("") }
    var viewer by remember { mutableStateOf<WebView?>(null) }
    val control = remember { context.assets.open("browser-control.js").bufferedReader().use { it.readText() } }
    fun send(command: String) {
        viewer?.evaluateJavascript(
            "window.relayControl?.(${JSONObject.quote(command)}) === true",
        ) { result -> warning = if (result == "true") "" else "Check the connection and HTTPS address." }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(8.dp)) {
        Row {
            TextButton(onClick = onClose) { Text("Chat") }
            TextButton(onClick = { online = false; address = "" }) { Text("Server") }
            if (online) {
                TextButton(onClick = { viewer?.reload() }) { Text("Retry") }
                TextButton(onClick = { delegate = !delegate }) { Text("Delegate") }
            }
        }
        if (!online) {
            Text("Use a trusted noVNC server over Tailscale. Everyone connected sees the same desktop. No private tabs.")
            OutlinedTextField(host, { host = it.trim().lowercase() }, singleLine = true,
                label = { Text("machine.tailnet.ts.net") })
            Button(enabled = endpointPattern.matches(host), onClick = {
                prefs.edit().putString("host", host).apply()
                online = true
                warning = ""
            }) { Text("Connect on 8443") }
            return@Column
        }
        Text("Shared • $host", style = MaterialTheme.typography.labelSmall)
        Row {
            OutlinedTextField(address, { address = it }, Modifier.weight(1f), singleLine = true,
                placeholder = { Text("https://…") })
            TextButton(onClick = { if (address.startsWith("https://")) send(address) else warning = "Enter HTTPS URL" }) { Text("Go") }
            TextButton(onClick = { tabs = !tabs }) { Text("Tabs") }
        }
        if (tabs) {
            Row {
                (1..9).forEach { n ->
                    TextButton(onClick = { send("tab:$n"); tabs = false }, modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(0.dp)) { Text(if (n == 9) "Last" else "$n") }
                }
            }
            TextButton(onClick = { send("new"); tabs = false }) { Text("New tab") }
        }
        if (delegate) {
            Text("Review the typed address above. Only that URL and your instructions enter the chat draft. Remove any secrets first.")
            OutlinedTextField(instructions, { instructions = it }, maxLines = 3, label = { Text("Task") })
            Button(onClick = {
                val uri = Uri.parse(address)
                if (uri.scheme != "https" || uri.host.isNullOrBlank() || uri.userInfo != null ||
                    address.any { it.isWhitespace() } || instructions.isBlank()) {
                    warning = "Enter a valid HTTPS URL and task."
                } else if (onDraft("Use the shared remote browser for this task: $instructions\nURL: $address")) {
                    onClose()
                } else warning = "Clear the chat draft or shorten the task first."
            }) { Text("Review in chat") }
        }
        if (warning.isNotEmpty()) Text(warning)
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).apply {
                    viewer = this
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    val origin = "https://$host:8443"
                    webViewClient = object : WebViewClient() {
                        private fun allowed(uri: Uri) = uri.scheme == "https" && uri.encodedAuthority == "$host:8443"
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = !allowed(request.url)
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                            if (allowed(request.url)) null else WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(byteArrayOf()))
                        override fun onPageFinished(view: WebView, url: String) {
                            if (allowed(Uri.parse(url))) {
                                view.evaluateJavascript(
                                    """import('/app/ui.js').then(({default:ui}) => {
                                        window.relayControl = cmd => ($control)(ui.rfb, cmd);
                                    });""", null,
                                )
                            }
                        }
                    }
                    loadUrl("$origin/vnc.html?autoconnect=1&resize=remote&reconnect=1&reconnect_delay=3000")
                }
            },
            onRelease = { viewer = null; it.stopLoading(); it.destroy() },
            update = {},
        )
    }
}
