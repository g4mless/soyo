package io.github.g4mless.soyo.ui

import android.app.Activity
import android.app.DownloadManager
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.view.WindowCompat
import io.github.g4mless.soyo.R
import io.github.g4mless.soyo.browser.Adblock
import io.github.g4mless.soyo.browser.SearchEngines
import io.github.g4mless.soyo.browser.Store
import io.github.g4mless.soyo.browser.UrlNormalizer
import java.io.ByteArrayInputStream
import java.io.File
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread
import kotlin.math.abs

private const val DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/131.0.0.0 Safari/537.36"

private class TabUi(
    val id: Long,
    val isPrivate: Boolean,
    url: String = "",
    title: String = "",
    group: String = ""
) {
    var url by mutableStateOf(url)
    var title by mutableStateOf(title)
    var group by mutableStateOf(group)
    var progress by mutableIntStateOf(0)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
    var blockedCount by mutableIntStateOf(0)
    val blockedHosts = mutableStateListOf<String>()
}

private enum class Panel { None, Overview, History, Bookmarks, Reading, Settings, Privacy, Reader, SiteSettings }

private fun displayHost(url: String): String {
    if (url.isEmpty() || url == "about:blank") return "Search or enter website"
    val host = Uri.parse(url).host
    return host?.removePrefix("www.") ?: url
}

private fun hostOf(url: String): String = Uri.parse(url).host?.lowercase() ?: ""

/**
 * Soyo browser: Safari-style compact floating bar (full tinted material,
 * built-in Compose only — capture blur over WebView flashes, see v0.1.2),
 * multi-tab + overview + private, history/bookmarks/reading list, reader,
 * per-site settings, and host-based adblock with privacy report.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrowserScreen(incomingUrl: String?) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val darkTheme = isSystemInDarkTheme()
    val store = remember { Store(context).also { Adblock.init(context) } }

    val tabs = remember { mutableStateListOf<TabUi>() }
    var activeId by remember { mutableStateOf(0L) }
    var nextId by remember { mutableStateOf(1L) }
    val webViews = remember { HashMap<Long, WebView>() }
    val thumbnails = remember { HashMap<Long, Bitmap>() }

    var editing by remember { mutableStateOf(false) }
    var editValue by remember { mutableStateOf(TextFieldValue("")) }
    var minimized by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf(Panel.None) }
    var overviewPrivate by remember { mutableStateOf(false) }
    var overviewQuery by remember { mutableStateOf("") }
    var groupFilter by remember { mutableStateOf<String?>(null) }
    var privateLocked by remember { mutableStateOf(store.privateLockEnabled) }
    var pendingPrivateAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var findOpen by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findInfo by remember { mutableStateOf("") }
    var readerTitle by remember { mutableStateOf("") }
    var readerText by remember { mutableStateOf("") }
    var readerFont by remember { mutableIntStateOf(17) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var backHistoryOpen by remember { mutableStateOf(false) }
    var groupDialogOpen by remember { mutableStateOf(false) }
    var groupInput by remember { mutableStateOf("") }
    var sslRequest by remember { mutableStateOf<Pair<SslErrorHandler, String>?>(null) }
    var permissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }
    var geoRequest by remember { mutableStateOf<Pair<String, GeolocationPermissions.Callback>?>(null) }
    var fileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    fun activeTab(): TabUi? = tabs.firstOrNull { it.id == activeId }
    fun activeWebView(): WebView? = webViews[activeId]

    fun persist() {
        val normal = tabs.filter { !it.isPrivate }
        store.saveTabs(
            normal.map { Store.TabState(it.url, it.title, it.group) },
            normal.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
        )
    }

    fun captureThumbnail(tab: TabUi) {
        val wv = webViews[tab.id] ?: return
        if (wv.width <= 0 || wv.height <= 0) return
        try {
            val scale = 360f / wv.width
            val bmp = Bitmap.createBitmap(360, (wv.height * scale).toInt().coerceIn(200, 640), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.scale(scale, scale)
            wv.draw(canvas)
            thumbnails[tab.id] = bmp
        } catch (e: Exception) { /* thumbnail is best-effort */ }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        fileCallback?.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
        fileCallback = null
    }

    val credentialLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            privateLocked = false
            pendingPrivateAction?.invoke()
        }
        pendingPrivateAction = null
    }

    fun requirePrivateUnlock(action: () -> Unit) {
        if (!store.privateLockEnabled || !privateLocked) { action(); return }
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val intent = km.createConfirmDeviceCredentialIntent("Soyo Private", "Unlock private tabs")
        if (intent == null) { privateLocked = false; action() } else {
            pendingPrivateAction = action
            credentialLauncher.launch(intent)
        }
    }

    fun applySiteSettings(tab: TabUi, wv: WebView) {
        val host = hostOf(tab.url)
        if (host.isEmpty()) return
        val desktop = store.siteString("desktop:$host") == "1"
        wv.settings.userAgentString = if (desktop) DESKTOP_UA else null
        wv.settings.javaScriptEnabled = store.siteString("js:$host") != "0"
        wv.settings.textZoom = store.siteString("zoom:$host")?.toIntOrNull() ?: 100
    }

    fun createWebView(tab: TabUi): WebView {
        webViews[tab.id]?.let { return it }
        val wv = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = !tab.isPrivate
                databaseEnabled = !tab.isPrivate
                cacheMode = if (tab.isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = true
                displayZoomControls = false
                mediaPlaybackRequiresUserGesture = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                safeBrowsingEnabled = true
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = false
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            if (tab.isPrivate) {
                clearCache(true)
                clearHistory()
                clearFormData()
            }

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    if (request.isForMainFrame) return null
                    val host = request.url.host ?: return null
                    val pageHost = hostOf(tab.url)
                    if (store.siteString("protection:$pageHost") == "off") return null
                    return if (Adblock.isBlocked(host, store.protectionMode)) {
                        tab.blockedCount++
                        if (host !in tab.blockedHosts && tab.blockedHosts.size < 200) {
                            tab.blockedHosts.add(host)
                        }
                        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    } else null
                }

                override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                    if (!url.isNullOrBlank() && url != "about:blank") tab.url = url
                    tab.canGoBack = view.canGoBack()
                    tab.canGoForward = view.canGoForward()
                }

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    tab.blockedCount = 0
                    tab.blockedHosts.clear()
                    if (!url.isNullOrBlank()) tab.url = url
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    if (!url.isNullOrBlank() && url != "about:blank") {
                        tab.url = url
                        tab.title = view.title.orEmpty()
                        if (!tab.isPrivate) store.addHistory(url, tab.title)
                        applySiteSettings(tab, view)
                        if (store.protectionMode != "Off" &&
                            store.siteString("protection:${hostOf(url)}") != "off"
                        ) {
                            view.evaluateJavascript(Adblock.cosmeticScript(store.protectionMode), null)
                        }
                        if (store.siteString("dark:${hostOf(url)}") == "1") {
                            view.evaluateJavascript(
                                "(function(){var s=document.createElement('style');" +
                                    "s.textContent='html{filter:invert(1) hue-rotate(180deg)}" +
                                    "img,video{filter:invert(1) hue-rotate(180deg)}';" +
                                    "document.documentElement.appendChild(s);})()",
                                null
                            )
                        }
                    }
                    tab.canGoBack = view.canGoBack()
                    tab.canGoForward = view.canGoForward()
                    persist()
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val uri = request.url
                    return when (uri.scheme?.lowercase()) {
                        "http", "https", "about", "data", "blob" -> {
                            // HTTPS upgrade for plain http navigations.
                            if (uri.scheme == "http" && uri.host != "localhost") {
                                view.loadUrl(uri.buildUpon().scheme("https").build().toString())
                                true
                            } else false
                        }
                        "intent" -> {
                            try {
                                val intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show()
                            }
                            true
                        }
                        else -> {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            } catch (e: Exception) {
                                Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show()
                            }
                            true
                        }
                    }
                }

                override fun onReceivedSslError(
                    view: WebView,
                    handler: SslErrorHandler,
                    error: android.net.http.SslError
                ) {
                    sslRequest = handler to (error.url ?: tab.url)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    tab.progress = newProgress
                }

                override fun onReceivedTitle(view: WebView, title: String?) {
                    if (!title.isNullOrBlank()) tab.title = title
                }

                override fun onShowFileChooser(
                    view: WebView,
                    callback: ValueCallback<Array<Uri>>,
                    params: FileChooserParams
                ): Boolean {
                    fileCallback?.onReceiveValue(null)
                    fileCallback = callback
                    fileLauncher.launch("*/*")
                    return true
                }

                override fun onPermissionRequest(request: PermissionRequest) {
                    val origin = request.origin?.host ?: ""
                    when (store.siteString("perm:$origin")) {
                        "allow" -> request.grant(request.resources)
                        "deny" -> request.deny()
                        else -> permissionRequest = request
                    }
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String,
                    callback: GeolocationPermissions.Callback
                ) {
                    when (store.siteString("geo:${Uri.parse(origin).host}")) {
                        "allow" -> callback.invoke(origin, true, false)
                        "deny" -> callback.invoke(origin, false, false)
                        else -> geoRequest = origin to callback
                    }
                }

                override fun onCreateWindow(
                    view: WebView,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message
                ): Boolean {
                    val transport = resultMsg.obj as WebView.WebViewTransport
                    val popup = WebView(context)
                    popup.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            v: WebView,
                            request: WebResourceRequest
                        ): Boolean {
                            // target=_blank opens a new tab, Safari-style.
                            val newTab = TabUi(nextId++, tab.isPrivate, group = tab.group)
                            tabs.add(newTab)
                            activeId = newTab.id
                            createWebView(newTab).loadUrl(request.url.toString())
                            persist()
                            return true
                        }
                    }
                    transport.webView = popup
                    resultMsg.sendToTarget()
                    return true
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                try {
                    val name = URLUtil.guessFileName(url, contentDisposition, mimeType)
                    val request = DownloadManager.Request(Uri.parse(url)).apply {
                        setMimeType(mimeType)
                        addRequestHeader("User-Agent", userAgent)
                        CookieManager.getInstance().getCookie(url)?.let {
                            addRequestHeader("Cookie", it)
                        }
                        setTitle(name)
                        setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                        )
                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
                    }
                    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    manager.enqueue(request)
                    Toast.makeText(context, "Downloading $name", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Download failed", Toast.LENGTH_SHORT).show()
                }
            }

            setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                if (tab.id == activeId) {
                    when {
                        scrollY <= 0 -> minimized = false
                        scrollY > oldScrollY + 24 -> minimized = true
                        scrollY < oldScrollY - 24 -> minimized = false
                    }
                }
            }
            setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
                if (isDoneCounting) {
                    findInfo = if (numberOfMatches == 0) "0/0"
                    else "${activeMatchOrdinal + 1}/$numberOfMatches"
                }
            }
        }
        webViews[tab.id] = wv
        return wv
    }

    fun newTab(isPrivate: Boolean, url: String = "", group: String = ""): TabUi {
        val tab = TabUi(nextId++, isPrivate, url = url, group = group)
        tabs.add(tab)
        activeId = tab.id
        minimized = false
        if (url.isNotBlank()) createWebView(tab).loadUrl(url)
        persist()
        return tab
    }

    fun switchTab(tab: TabUi) {
        activeTab()?.let { captureThumbnail(it) }
        activeId = tab.id
        minimized = false
        panel = Panel.None
        if (tab.url.isNotBlank() && webViews[tab.id] == null) {
            createWebView(tab).loadUrl(tab.url)
        }
        persist()
    }

    fun closeTab(tab: TabUi) {
        val idx = tabs.indexOf(tab)
        webViews.remove(tab.id)?.apply {
            stopLoading()
            if (tab.isPrivate) { clearCache(true); clearHistory() }
            destroy()
        }
        thumbnails.remove(tab.id)
        tabs.remove(tab)
        if (activeId == tab.id) {
            val next = tabs.getOrNull(idx.coerceAtMost(tabs.size - 1))
                ?: tabs.lastOrNull()
            if (next == null) newTab(tab.isPrivate) else activeId = next.id
        }
        persist()
    }

    fun loadInActive(raw: String) {
        val tab = activeTab() ?: newTab(false)
        val target = UrlNormalizer.normalize(raw, store.searchEngine)
        tab.url = if (target == "about:blank") "" else target
        createWebView(tab).loadUrl(target)
        minimized = false
    }

    // Initial tabs: restore session (normal tabs only) or one empty tab.
    LaunchedEffect(Unit) {
        if (tabs.isEmpty()) {
            val (saved, savedActive) = store.loadTabs()
            if (saved.isEmpty()) {
                newTab(false)
            } else {
                saved.forEach { s ->
                    val t = TabUi(nextId++, false, url = s.url, title = s.title, group = s.group)
                    tabs.add(t)
                }
                val chosen = tabs.getOrNull(savedActive) ?: tabs.first()
                activeId = chosen.id
                if (chosen.url.isNotBlank()) createWebView(chosen).loadUrl(chosen.url)
            }
        }
    }

    LaunchedEffect(incomingUrl) {
        if (!incomingUrl.isNullOrBlank() && tabs.isNotEmpty()) {
            val tab = activeTab()
            if (tab == null || tab.url.isNotBlank()) newTab(false)
            loadInActive(incomingUrl)
        }
    }

    val tab = activeTab()
    val currentUrl = tab?.url ?: ""
    val progress = tab?.progress ?: 0
    val loading = progress in 1..99

    BackHandler(enabled = panel != Panel.None || editing || findOpen || minimized || (tab?.canGoBack == true)) {
        when {
            panel != Panel.None -> panel = Panel.None
            editing -> { editing = false; keyboard?.hide() }
            findOpen -> { findOpen = false; activeWebView()?.clearMatches() }
            minimized -> minimized = false
            tab?.canGoBack == true -> activeWebView()?.goBack()
        }
    }

    val glassColor = if (darkTheme) Color(0xE62A2E2C) else Color(0xE6FFFFFF)
    val glassContentColor = if (darkTheme) Color.White else Color(0xFF1A1C1B)
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
    val glassBorder = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val barWidthFraction by animateFloatAsState(
        targetValue = if (minimized && !editing) 0.44f else 1f, label = "barWidth"
    )
    val webBottomInset by animateDpAsState(
        targetValue = if (minimized && !editing) 46.dp else 74.dp, label = "webBottomInset"
    )
    val barBottomPadding by animateDpAsState(
        targetValue = if (minimized && !editing) 8.dp else 12.dp, label = "barBottomPadding"
    )
    val barHeight by animateDpAsState(
        targetValue = if (minimized && !editing) 34.dp else 50.dp, label = "barHeight"
    )

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        if (tab != null && tab.url.isNotBlank()) {
          key(tab.id) {
            AndroidView(
                factory = { ctx ->
                    val wv = createWebView(tab)
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv
                },
                update = { wv ->
                    val wanted = createWebView(tab)
                    if (wv !== wanted) {
                        // Active tab changed: swap handled by key below.
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(bottom = webBottomInset)
            )
          }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = barBottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (editing && suggestions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = glassColor,
                    contentColor = glassContentColor,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth().border(1.dp, glassBorder, RoundedCornerShape(18.dp))
                ) {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        suggestions.take(6).forEach { s ->
                            Text(
                                s, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                                    .clickable {
                                        editing = false; keyboard?.hide(); loadInActive(s)
                                    }
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (findOpen) {
                Surface(
                    shape = CircleShape, color = glassColor,
                    contentColor = glassContentColor, shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                        .border(1.dp, glassBorder, CircleShape)
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = findQuery,
                            onValueChange = {
                                findQuery = it
                                if (it.isBlank()) { activeWebView()?.clearMatches(); findInfo = "" }
                                else activeWebView()?.findAllAsync(it)
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = glassContentColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                activeWebView()?.findNext(true)
                            }),
                            modifier = Modifier.weight(1f)
                        )
                        Text(findInfo, style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { activeWebView()?.findNext(false) }) { Text("‹") }
                        TextButton(onClick = { activeWebView()?.findNext(true) }) { Text("›") }
                        TextButton(onClick = {
                            findOpen = false; activeWebView()?.clearMatches()
                        }) { Text("Done") }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (loading) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth(0.92f).height(2.dp).clip(CircleShape)
                )
                Spacer(Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(barWidthFraction).height(barHeight).animateContentSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = !editing && !minimized,
                    enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()
                ) {
                    Surface(
                        shape = CircleShape, color = glassColor,
                        contentColor = glassContentColor, shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxHeight().border(1.dp, glassBorder, CircleShape)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(50.dp).combinedClickable(
                                    onClick = { if (tab?.canGoBack == true) activeWebView()?.goBack() },
                                    onLongClick = { backHistoryOpen = true }
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = glassContentColor.copy(
                                        alpha = if (tab?.canGoBack == true) 1f else 0.35f
                                    )
                                )
                            }
                            if (tab?.canGoForward == true) {
                                IconButton(
                                    onClick = { activeWebView()?.goForward() },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
                                }
                            }
                        }
                    }
                }

                // Address pill: tap to edit/expand, swipe sideways = switch tab,
                // swipe up = tab overview (Safari Compact gestures).
                var dragX by remember { mutableStateOf(0f) }
                var dragY by remember { mutableStateOf(0f) }
                Surface(
                    shape = CircleShape, color = glassColor,
                    contentColor = glassContentColor, shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f).fillMaxHeight()
                        .border(1.dp, glassBorder, CircleShape)
                        .pointerInput(activeId, editing) {
                            if (!editing) {
                                detectDragGestures(
                                    onDragStart = { dragX = 0f; dragY = 0f },
                                    onDragEnd = {
                                        when {
                                            dragY < -70f && abs(dragY) > abs(dragX) -> {
                                                activeTab()?.let { captureThumbnail(it) }
                                                overviewPrivate = tab?.isPrivate == true
                                                panel = Panel.Overview
                                            }
                                            dragX > 70f -> {
                                                val same = tabs.filter { it.isPrivate == (tab?.isPrivate == true) }
                                                val i = same.indexOfFirst { it.id == activeId }
                                                same.getOrNull(i - 1)?.let { switchTab(it) }
                                            }
                                            dragX < -70f -> {
                                                val same = tabs.filter { it.isPrivate == (tab?.isPrivate == true) }
                                                val i = same.indexOfFirst { it.id == activeId }
                                                same.getOrNull(i + 1)?.let { switchTab(it) }
                                            }
                                        }
                                    }
                                ) { change, dragAmount ->
                                    change.consume()
                                    dragX += dragAmount.x
                                    dragY += dragAmount.y
                                }
                            }
                        }
                        .clickable(enabled = !editing) {
                            if (minimized) minimized = false else {
                                editValue = TextFieldValue(
                                    text = currentUrl,
                                    selection = TextRange(0, currentUrl.length)
                                )
                                editing = true
                            }
                        }
                ) {
                    if (editing) {
                        val focusRequester = remember { FocusRequester() }
                        LaunchedEffect(Unit) { focusRequester.requestFocus() }
                        LaunchedEffect(editValue.text) {
                            val q = editValue.text.trim()
                            if (q.isEmpty() || q == currentUrl) { suggestions = emptyList(); return@LaunchedEffect }
                            val local = (store.history() + store.bookmarks())
                                .filter { it.url.contains(q, true) || it.title.contains(q, true) }
                                .map { it.url }.distinct()
                            suggestions = local
                            if (store.suggestionsEnabled && !q.contains('.')) {
                                thread {
                                    try {
                                        val url = "https://duckduckgo.com/ac/?q=" +
                                            URLEncoder.encode(q, "UTF-8")
                                        val body = URL(url).openStream().bufferedReader().readText()
                                        val arr = org.json.JSONArray(body)
                                        val remote = List(arr.length()) {
                                            arr.getJSONObject(it).optString("phrase")
                                        }.filter { it.isNotBlank() }
                                        suggestions = (local + remote).distinct()
                                    } catch (e: Exception) { /* suggestions are optional */ }
                                }
                            }
                        }
                        BasicTextField(
                            value = editValue,
                            onValueChange = { editValue = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = glassContentColor, fontSize = 16.sp
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(onGo = {
                                editing = false; keyboard?.hide(); loadInActive(editValue.text)
                            }),
                            modifier = Modifier.fillMaxSize().focusRequester(focusRequester)
                                .padding(horizontal = 18.dp),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (editValue.text.isEmpty()) {
                                        Text("Search or enter website",
                                            color = glassContentColor.copy(alpha = 0.5f))
                                    }
                                    inner()
                                }
                            }
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (tab?.isPrivate == true) {
                                Icon(Icons.Filled.Lock, contentDescription = "Private",
                                    modifier = Modifier.size(14.dp), tint = glassContentColor)
                                Spacer(Modifier.width(6.dp))
                            } else if (currentUrl.startsWith("https://")) {
                                Icon(Icons.Filled.Lock, contentDescription = "Secure",
                                    modifier = Modifier.size(14.dp),
                                    tint = glassContentColor.copy(alpha = 0.6f))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = displayHost(currentUrl),
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = if (minimized) MaterialTheme.typography.bodyMedium
                                else MaterialTheme.typography.bodyLarge,
                                color = glassContentColor.copy(
                                    alpha = if (currentUrl.isEmpty()) 0.5f else 1f
                                ),
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (currentUrl.isNotEmpty() && !minimized) {
                                IconButton(
                                    onClick = {
                                        if (loading) activeWebView()?.stopLoading()
                                        else activeWebView()?.reload()
                                    },
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Icon(
                                        if (loading) Icons.Filled.Close else Icons.Filled.Refresh,
                                        contentDescription = if (loading) "Stop" else "Reload",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !editing && !minimized,
                    enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()
                ) {
                    Box {
                        Surface(
                            shape = CircleShape, color = glassColor,
                            contentColor = glassContentColor, shadowElevation = 0.dp,
                            modifier = Modifier.size(50.dp).border(1.dp, glassBorder, CircleShape)
                        ) {
                            IconButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxSize()) {
                                Text("•••", style = MaterialTheme.typography.titleMedium, color = glassContentColor)
                            }
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            @Composable
                            fun item(label: String, enabled: Boolean = true, action: () -> Unit) {
                                DropdownMenuItem(
                                    text = { Text(label) }, enabled = enabled,
                                    onClick = { menuOpen = false; action() }
                                )
                            }
                            item("New Tab") { newTab(false) }
                            item("New Private Tab") {
                                requirePrivateUnlock { newTab(true) }
                            }
                            item("Tabs (${tabs.size})") {
                                activeTab()?.let { captureThumbnail(it) }
                                overviewPrivate = tab?.isPrivate == true
                                panel = Panel.Overview
                            }
                            HorizontalDivider()
                            item("Reload", currentUrl.isNotEmpty()) { activeWebView()?.reload() }
                            item(
                                if (store.isBookmarked(currentUrl)) "Remove Bookmark" else "Add Bookmark",
                                currentUrl.isNotEmpty()
                            ) {
                                val added = store.toggleBookmark(currentUrl, tab?.title ?: "")
                                Toast.makeText(context,
                                    if (added) "Bookmarked" else "Bookmark removed",
                                    Toast.LENGTH_SHORT).show()
                                refreshTick++
                            }
                            item("Add to Reading List", currentUrl.isNotEmpty()) {
                                val wv = activeWebView()
                                val file = File(context.filesDir,
                                    "reading-${System.currentTimeMillis()}.mht")
                                wv?.saveWebArchive(file.absolutePath, false) { path ->
                                    store.addReading(currentUrl, tab?.title ?: "", path ?: "")
                                    Toast.makeText(context, "Saved for offline reading",
                                        Toast.LENGTH_SHORT).show()
                                }
                            }
                            item("Reader", currentUrl.isNotEmpty()) {
                                activeWebView()?.evaluateJavascript(
                                    """(function(){var a=document.querySelector('article')||document.body;
                                    var t=a?a.innerText:'';return JSON.stringify(
                                    {title:document.title,text:t.slice(0,60000)});})()"""
                                ) { raw ->
                                    try {
                                        val decoded = org.json.JSONTokener(raw).nextValue() as String
                                        val obj = org.json.JSONObject(decoded)
                                        readerTitle = obj.optString("title")
                                        readerText = obj.optString("text")
                                        panel = Panel.Reader
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Reader unavailable here",
                                            Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            item("Find in Page", currentUrl.isNotEmpty()) { findOpen = true }
                            HorizontalDivider()
                            item("Privacy Report (${tab?.blockedCount ?: 0} blocked)") {
                                panel = Panel.Privacy
                            }
                            item("Website Settings", currentUrl.isNotEmpty()) {
                                panel = Panel.SiteSettings
                            }
                            item("Tab Group${if (tab?.group.isNullOrBlank()) "" else ": ${tab?.group}"}") {
                                groupInput = tab?.group ?: ""
                                groupDialogOpen = true
                            }
                            HorizontalDivider()
                            item("History") { panel = Panel.History }
                            item("Bookmarks") { panel = Panel.Bookmarks }
                            item("Reading List") { panel = Panel.Reading }
                            item("Downloads") {
                                try {
                                    context.startActivity(
                                        Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
                                    )
                                } catch (e: Exception) {
                                    Toast.makeText(context, "No downloads app",
                                        Toast.LENGTH_SHORT).show()
                                }
                            }
                            HorizontalDivider()
                            item("Share", currentUrl.isNotEmpty()) {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT,
                                        UrlNormalizer.stripTrackingParams(currentUrl))
                                }
                                context.startActivity(Intent.createChooser(send, null))
                            }
                            item("Copy Link", currentUrl.isNotEmpty()) {
                                clipboard.setText(AnnotatedString(
                                    UrlNormalizer.stripTrackingParams(currentUrl)))
                                Toast.makeText(context, "Link copied (tracking removed)",
                                    Toast.LENGTH_SHORT).show()
                            }
                            item("Add to Home Screen", currentUrl.isNotEmpty()) {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl))
                                        .setPackage(context.packageName)
                                    val info = ShortcutInfoCompat.Builder(
                                        context, "site-${hostOf(currentUrl)}"
                                    )
                                        .setShortLabel(displayHost(currentUrl))
                                        .setIcon(IconCompat.createWithResource(
                                            context, R.mipmap.ic_launcher))
                                        .setIntent(intent)
                                        .build()
                                    ShortcutManagerCompat.requestPinShortcut(context, info, null)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Shortcut not supported",
                                        Toast.LENGTH_SHORT).show()
                                }
                            }
                            HorizontalDivider()
                            item("Settings") { panel = Panel.Settings }
                        }
                    }
                }
            }
        }

        // ---------- Panels ----------
        if (panel == Panel.Overview) {
            val shown = tabs.filter { it.isPrivate == overviewPrivate }
                .filter { groupFilter == null || it.group == groupFilter }
                .filter {
                    overviewQuery.isBlank() ||
                        it.title.contains(overviewQuery, true) ||
                        it.url.contains(overviewQuery, true)
                }
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            ) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp)
                    ) {
                        listOf(false to "Tabs", true to "Private").forEach { (priv, label) ->
                            val selected = overviewPrivate == priv
                            Box(
                                Modifier.weight(1f).clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.surface
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        if (priv) requirePrivateUnlock { overviewPrivate = true }
                                        else overviewPrivate = false
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(label) }
                        }
                    }
                    val groups = tabs.filter { !it.isPrivate }
                        .map { it.group }.filter { it.isNotBlank() }.distinct()
                    if (!overviewPrivate && groups.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (listOf<String?>(null) + groups).forEach { g ->
                                val selected = groupFilter == g
                                Box(
                                    Modifier.clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { groupFilter = g }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) { Text(g ?: "All") }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(shown, key = { it.id }) { t ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                                    .border(
                                        if (t.id == activeId) 2.dp else 0.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(18.dp)
                                    )
                                    .clickable { switchTab(t) }
                            ) {
                                Column {
                                    Row(
                                        Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            t.title.ifBlank { displayHost(t.url) },
                                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { closeTab(t) },
                                            modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Filled.Close, contentDescription = "Close tab",
                                                modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    val thumb = thumbnails[t.id]
                                    if (thumb != null) {
                                        Image(
                                            bitmap = thumb.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().height(180.dp)
                                        )
                                    } else {
                                        Box(
                                            Modifier.fillMaxWidth().height(180.dp)
                                                .background(MaterialTheme.colorScheme.surface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(displayHost(t.url),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Text(
                                        displayHost(t.url) +
                                            if (t.group.isNotBlank()) " · ${t.group}" else "",
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = overviewQuery,
                            onValueChange = { overviewQuery = it },
                            placeholder = { Text("Search Tabs") },
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (overviewPrivate) requirePrivateUnlock {
                                panel = Panel.None; newTab(true)
                            } else { panel = Panel.None; newTab(false) }
                        }) { Text("+", style = MaterialTheme.typography.headlineMedium) }
                        TextButton(onClick = { panel = Panel.None }) { Text("Done") }
                    }
                    if (overviewPrivate) {
                        Text(
                            "Private tabs are not saved to history or session. " +
                                "Note: WebView cookies/storage are shared per app, " +
                                "so isolation is best-effort.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        @Composable
        fun listPanel(
            title: String,
            entries: List<Store.Entry>,
            emptyText: String,
            onOpen: (Store.Entry) -> Unit,
            onDelete: ((Store.Entry) -> Unit)? = null,
            footer: (@Composable () -> Unit)? = null
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            ) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = { panel = Panel.None }) { Text("Done") }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (entries.isEmpty()) {
                        Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LazyColumn(Modifier.weight(1f)) {
                        items(entries, key = { it.url + it.time }) { e ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onOpen(e) }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(e.title, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis)
                                    Text(e.url, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (onDelete != null) {
                                    IconButton(onClick = { onDelete(e); refreshTick++ }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Delete",
                                            modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                    footer?.invoke()
                }
            }
        }

        // refreshTick read to recompose lists after mutations
        val tick = refreshTick
        when (panel) {
            Panel.History -> listPanel(
                "History", if (tick >= 0) store.history() else emptyList(),
                "No history yet.",
                onOpen = { panel = Panel.None; loadInActive(it.url) },
                footer = {
                    TextButton(onClick = { store.clearHistory(); refreshTick++ }) {
                        Text("Clear History")
                    }
                }
            )
            Panel.Bookmarks -> listPanel(
                "Bookmarks", if (tick >= 0) store.bookmarks() else emptyList(),
                "No bookmarks yet. Add one from the ••• menu.",
                onOpen = { panel = Panel.None; loadInActive(it.url) },
                onDelete = { store.removeBookmark(it.url) }
            )
            Panel.Reading -> listPanel(
                "Reading List", if (tick >= 0) store.reading() else emptyList(),
                "Nothing saved. Use Add to Reading List in the ••• menu.",
                onOpen = { e ->
                    panel = Panel.None
                    val f = File(e.extra)
                    if (f.exists()) {
                        val t = activeTab() ?: newTab(false)
                        t.url = e.url
                        createWebView(t).loadUrl("file://${f.absolutePath}")
                    } else loadInActive(e.url)
                },
                onDelete = { store.removeReading(it.url) }
            )
            else -> {}
        }

        if (panel == Panel.Reader) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            ) {
                Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { readerFont = (readerFont - 1).coerceAtLeast(13) }) {
                            Text("A-")
                        }
                        TextButton(onClick = { readerFont = (readerFont + 1).coerceAtMost(26) }) {
                            Text("A+")
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { panel = Panel.None }) { Text("Done") }
                    }
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(readerTitle, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(14.dp))
                        Text(readerText, fontSize = readerFont.sp,
                            lineHeight = (readerFont * 1.55f).sp)
                        Spacer(Modifier.height(40.dp))
                    }
                }
            }
        }

        if (panel == Panel.Privacy) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            ) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Privacy Report", style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = { panel = Panel.None }) { Text("Done") }
                    }
                    Text(
                        "${tab?.blockedCount ?: 0} trackers/ads blocked on ${displayHost(currentUrl)}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Mode: ${store.protectionMode} · Statistics stay on this device.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(Modifier.weight(1f)) {
                        items(tab?.blockedHosts?.toList() ?: emptyList()) { h ->
                            Text(h, Modifier.padding(vertical = 6.dp))
                            HorizontalDivider()
                        }
                    }
                    val host = hostOf(currentUrl)
                    var siteProtection by remember(currentUrl, refreshTick) {
                        mutableStateOf(store.siteString("protection:$host") != "off")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Protection on this site", Modifier.weight(1f))
                        Switch(checked = siteProtection, onCheckedChange = {
                            siteProtection = it
                            store.putSiteString("protection:$host", if (it) null else "off")
                            activeWebView()?.reload()
                        })
                    }
                }
            }
        }

        if (panel == Panel.SiteSettings) {
            val host = hostOf(currentUrl)
            var desktop by remember(currentUrl, refreshTick) {
                mutableStateOf(store.siteString("desktop:$host") == "1")
            }
            var js by remember(currentUrl, refreshTick) {
                mutableStateOf(store.siteString("js:$host") != "0")
            }
            var dark by remember(currentUrl, refreshTick) {
                mutableStateOf(store.siteString("dark:$host") == "1")
            }
            var zoom by remember(currentUrl, refreshTick) {
                mutableIntStateOf(store.siteString("zoom:$host")?.toIntOrNull() ?: 100)
            }
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            ) {
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(displayHost(currentUrl),
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = { panel = Panel.None }) { Text("Done") }
                    }
                    @Composable
                    fun toggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, Modifier.weight(1f))
                            Switch(checked = value, onCheckedChange = onChange)
                        }
                    }
                    toggleRow("Desktop Website", desktop) {
                        desktop = it
                        store.putSiteString("desktop:$host", if (it) "1" else null)
                        tab?.let { t -> applySiteSettings(t, createWebView(t)) }
                        activeWebView()?.reload()
                    }
                    toggleRow("JavaScript", js) {
                        js = it
                        store.putSiteString("js:$host", if (it) null else "0")
                        tab?.let { t -> applySiteSettings(t, createWebView(t)) }
                        activeWebView()?.reload()
                    }
                    toggleRow("Dark Mode (forced)", dark) {
                        dark = it
                        store.putSiteString("dark:$host", if (it) "1" else null)
                        activeWebView()?.reload()
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Text Zoom", Modifier.weight(1f))
                        TextButton(onClick = {
                            zoom = (zoom - 10).coerceAtLeast(50)
                            store.putSiteString("zoom:$host", zoom.toString())
                            tab?.let { t -> applySiteSettings(t, createWebView(t)) }
                        }) { Text("A-") }
                        Text("$zoom%")
                        TextButton(onClick = {
                            zoom = (zoom + 10).coerceAtMost(200)
                            store.putSiteString("zoom:$host", zoom.toString())
                            tab?.let { t -> applySiteSettings(t, createWebView(t)) }
                        }) { Text("A+") }
                    }
                    Text(
                        "Settings are remembered per site, on this device only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (panel == Panel.Settings) {
            var engine by remember(refreshTick) { mutableStateOf(store.searchEngine) }
            var mode by remember(refreshTick) { mutableStateOf(store.protectionMode) }
            var sugg by remember(refreshTick) { mutableStateOf(store.suggestionsEnabled) }
            var plock by remember(refreshTick) { mutableStateOf(store.privateLockEnabled) }
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            ) {
                Column(
                    Modifier.fillMaxSize().padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Settings", style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = { panel = Panel.None }) { Text("Done") }
                    }
                    Text("Search Engine", style = MaterialTheme.typography.titleMedium)
                    SearchEngines.names.forEach { name ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                engine = name; store.searchEngine = name
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, Modifier.weight(1f))
                            if (engine == name) Text("✓")
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Protection", style = MaterialTheme.typography.titleMedium)
                    listOf(
                        "Standard" to "EasyList + EasyPrivacy + ABPindo + cosmetic filtering",
                        "Ketat" to "Standard + annoyance, cookie banners, social widgets",
                        "Off" to "No blocking"
                    ).forEach { (name, desc) ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                mode = name; store.protectionMode = name
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(name)
                                Text(desc, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (mode == name) Text("✓")
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Search Suggestions")
                            Text("Sends typed text to DuckDuckGo for suggestions",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = sugg, onCheckedChange = {
                            sugg = it; store.suggestionsEnabled = it
                        })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Lock Private Tabs")
                            Text("Require device unlock to open private tabs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = plock, onCheckedChange = {
                            plock = it; store.privateLockEnabled = it
                            privateLocked = it
                        })
                    }
                    Spacer(Modifier.height(24.dp))
                    TextButton(onClick = {
                        try {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                            )
                        } catch (e: Exception) {
                            Toast.makeText(context, "Open Android Settings > Default apps",
                                Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Set Soyo as Default Browser") }
                    TextButton(onClick = {
                        CookieManager.getInstance().removeAllCookies(null)
                        WebStorage.getInstance().deleteAllData()
                        webViews.values.forEach { it.clearCache(true); it.clearHistory(); it.clearFormData() }
                        store.clearHistory()
                        Toast.makeText(context, "Browsing data cleared", Toast.LENGTH_SHORT).show()
                        refreshTick++
                    }) { Text("Clear Browsing Data") }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "Soyo sends no telemetry and has no account. Blocklists: " +
                            "EasyList, EasyPrivacy, ABPindo, Fanboy (GPL3 / CC BY-SA 3.0).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // ---------- Dialogs ----------
        if (backHistoryOpen) {
            val wv = activeWebView()
            val list = wv?.copyBackForwardList()
            val items = if (list == null) emptyList() else
                (0 until list.size).map { i ->
                    i to (list.getItemAtIndex(i).title?.ifBlank { null }
                        ?: list.getItemAtIndex(i).url ?: "")
                }.reversed()
            AlertDialog(
                onDismissRequest = { backHistoryOpen = false },
                title = { Text("Tab History") },
                text = {
                    LazyColumn {
                        items(items) { (index, label) ->
                            Text(
                                label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    val steps = index - (list?.currentIndex ?: 0)
                                    if (steps != 0) wv?.goBackOrForward(steps)
                                    backHistoryOpen = false
                                }.padding(vertical = 10.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { backHistoryOpen = false }) { Text("Close") }
                }
            )
        }

        if (groupDialogOpen) {
            AlertDialog(
                onDismissRequest = { groupDialogOpen = false },
                title = { Text("Tab Group") },
                text = {
                    OutlinedTextField(
                        value = groupInput, onValueChange = { groupInput = it },
                        placeholder = { Text("Group name (empty = none)") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        tab?.group = groupInput.trim()
                        persist(); groupDialogOpen = false
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { groupDialogOpen = false }) { Text("Cancel") }
                }
            )
        }

        sslRequest?.let { (handler, url) ->
            AlertDialog(
                onDismissRequest = { handler.cancel(); sslRequest = null },
                title = { Text("Secure connection failed") },
                text = { Text("The certificate for ${displayHost(url)} could not be verified. Continue anyway?") },
                confirmButton = {
                    TextButton(onClick = { handler.proceed(); sslRequest = null }) {
                        Text("Continue")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { handler.cancel(); sslRequest = null }) {
                        Text("Go Back")
                    }
                }
            )
        }

        permissionRequest?.let { request ->
            val origin = request.origin?.host ?: "This site"
            AlertDialog(
                onDismissRequest = { request.deny(); permissionRequest = null },
                title = { Text("Allow camera/microphone?") },
                text = { Text("$origin wants to use your camera or microphone.") },
                confirmButton = {
                    TextButton(onClick = {
                        store.putSiteString("perm:$origin", "allow")
                        request.grant(request.resources); permissionRequest = null
                    }) { Text("Allow") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        store.putSiteString("perm:$origin", "deny")
                        request.deny(); permissionRequest = null
                    }) { Text("Deny") }
                }
            )
        }

        geoRequest?.let { (origin, callback) ->
            val host = Uri.parse(origin).host ?: origin
            AlertDialog(
                onDismissRequest = { callback.invoke(origin, false, false); geoRequest = null },
                title = { Text("Allow location?") },
                text = { Text("$host wants to use your location.") },
                confirmButton = {
                    TextButton(onClick = {
                        store.putSiteString("geo:$host", "allow")
                        callback.invoke(origin, true, false); geoRequest = null
                    }) { Text("Allow") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        store.putSiteString("geo:$host", "deny")
                        callback.invoke(origin, false, false); geoRequest = null
                    }) { Text("Deny") }
                }
            )
        }
    }
}
