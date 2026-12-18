package io.github.g4mless.soyo.ui

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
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
import android.webkit.WebSettings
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import dev.chrisbanes.haze.materials.CupertinoMaterials
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import io.github.g4mless.soyo.browser.UrlNormalizer

private const val DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/131.0.0.0 Safari/537.36"

/**
 * v0.1 shell: one tab, an empty start page, and the Safari-style compact
 * floating bar (expanded / minimized / editing states).
 *
 * The bar material is Haze backdrop blur (Cupertino thin) over the WebView,
 * with the style's tint as fallback if capture fails on a device.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun BrowserScreen(incomingUrl: String?) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val darkTheme = isSystemInDarkTheme()

    var currentUrl by rememberSaveable { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var editValue by remember { mutableStateOf(TextFieldValue("")) }
    var minimized by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var desktopMode by rememberSaveable { mutableStateOf(false) }
    var fileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        fileCallback?.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
        fileCallback = null
    }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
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
            CookieManager.getInstance().let { cookies ->
                cookies.setAcceptCookie(true)
                cookies.setAcceptThirdPartyCookies(this, false)
            }

            webViewClient = object : WebViewClient() {
                override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                    currentUrl = url.orEmpty()
                    canGoBack = view.canGoBack()
                    canGoForward = view.canGoForward()
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    currentUrl = url.orEmpty()
                    canGoBack = view.canGoBack()
                    canGoForward = view.canGoForward()
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val uri = request.url
                    return when (uri.scheme?.lowercase()) {
                        "http", "https", "about", "data", "blob" -> false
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
                    handler.cancel()
                    Toast.makeText(context, "Secure connection failed", Toast.LENGTH_SHORT).show()
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    progress = newProgress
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
                    // Privacy default: deny. Per-site prompts come with per-site settings.
                    request.deny()
                }

                override fun onGeolocationPermissionsShowPrompt(
                    origin: String,
                    callback: GeolocationPermissions.Callback
                ) {
                    callback.invoke(origin, false, false)
                }

                override fun onCreateWindow(
                    view: WebView,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message
                ): Boolean {
                    // target=_blank / window.open: load in the same tab for now.
                    val transport = resultMsg.obj as WebView.WebViewTransport
                    val popup = WebView(context)
                    popup.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            v: WebView,
                            request: WebResourceRequest
                        ): Boolean {
                            view.loadUrl(request.url.toString())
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
                    val request = DownloadManager.Request(Uri.parse(url)).apply {
                        setMimeType(mimeType)
                        addRequestHeader("User-Agent", userAgent)
                        setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType))
                        setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                        )
                        setDestinationInExternalPublicDir(
                            Environment.DIRECTORY_DOWNLOADS,
                            URLUtil.guessFileName(url, contentDisposition, mimeType)
                        )
                    }
                    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    manager.enqueue(request)
                    Toast.makeText(context, "Downloading…", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Download failed", Toast.LENGTH_SHORT).show()
                }
            }

            setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                when {
                    scrollY <= 0 -> minimized = false
                    scrollY > oldScrollY + 24 -> minimized = true
                    scrollY < oldScrollY - 24 -> minimized = false
                }
            }
        }
    }

    LaunchedEffect(incomingUrl) {
        if (!incomingUrl.isNullOrBlank()) {
            webView.loadUrl(UrlNormalizer.normalize(incomingUrl))
        }
    }

    BackHandler(enabled = editing || canGoBack || minimized) {
        when {
            editing -> {
                editing = false
                keyboard?.hide()
            }
            minimized -> minimized = false
            canGoBack -> webView.goBack()
        }
    }

    val glassContentColor = if (darkTheme) Color.White else Color(0xFF1A1C1B)
    // Real backdrop blur via Haze (Cupertino thin material). The WebView is
    // the haze source; if capture fails on a device the tinted style still
    // renders as a translucent scrim.
    val hazeState = remember { HazeState() }
    val glassStyle = CupertinoMaterials.thin()

    // Content stays clear of the status/navigation bars, so the system bar
    // icons sit on the theme background and keep readable contrast.
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
    val glassBorder = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val loading = progress in 1..99
    val barWidthFraction by animateFloatAsState(
        targetValue = if (minimized && !editing) 0.44f else 1f,
        label = "barWidth"
    )
    // Reserve space below the web viewport so page content (e.g. a site's
    // own bottom nav) is never hidden under the floating bar. The reserve
    // shrinks with the minimized pill, like Safari reclaiming the viewport.
    val webBottomInset by animateDpAsState(
        targetValue = if (minimized && !editing) 46.dp else 74.dp,
        label = "webBottomInset"
    )
    val barBottomPadding by animateDpAsState(
        targetValue = if (minimized && !editing) 8.dp else 12.dp,
        label = "barBottomPadding"
    )
    val barHeight by animateDpAsState(
        targetValue = if (minimized && !editing) 34.dp else 50.dp,
        label = "barHeight"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AndroidView(
            factory = { webView },
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = webBottomInset)
                .haze(hazeState)
        )

        // Empty start page: nothing but the bar. No favorites, no history on screen.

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
            if (loading) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(2.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth(barWidthFraction)
                    .height(barHeight)
                    .animateContentSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = !editing && !minimized,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        contentColor = glassContentColor,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .hazeChild(hazeState, glassStyle)
                            .border(1.dp, glassBorder, CircleShape)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (webView.canGoBack()) webView.goBack() },
                                enabled = canGoBack,
                                modifier = Modifier.size(50.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                            if (canGoForward) {
                                IconButton(
                                    onClick = { if (webView.canGoForward()) webView.goForward() },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Forward"
                                    )
                                }
                            }
                        }
                    }
                }

                // Address pill
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    contentColor = glassContentColor,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                            .hazeChild(hazeState, glassStyle)
                            .border(1.dp, glassBorder, CircleShape)
                        .clickable(enabled = !editing) {
                            if (minimized) {
                                minimized = false
                            } else {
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
                        BasicTextField(
                            value = editValue,
                            onValueChange = { editValue = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 16.sp
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    val target = UrlNormalizer.normalize(editValue.text)
                                    editing = false
                                    keyboard?.hide()
                                    webView.loadUrl(target)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxSize()
                                .focusRequester(focusRequester)
                                .padding(horizontal = 18.dp),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (editValue.text.isEmpty()) {
                                        Text(
                                            "Search or enter website",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 16.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentUrl.startsWith("https://")) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = "Secure",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = displayHost(currentUrl),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = if (minimized) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                                color = if (currentUrl.isEmpty()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (currentUrl.isNotEmpty() && !minimized) {
                                IconButton(
                                    onClick = {
                                        if (loading) webView.stopLoading() else webView.reload()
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
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            contentColor = glassContentColor,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                            .hazeChild(hazeState, glassStyle)
                            .border(1.dp, glassBorder, CircleShape)
                        ) {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text("•••", style = MaterialTheme.typography.titleMedium, color = glassContentColor)
                            }
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Reload") },
                                leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                                enabled = currentUrl.isNotEmpty(),
                                onClick = {
                                    menuOpen = false
                                    webView.reload()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share") },
                                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                                enabled = currentUrl.isNotEmpty(),
                                onClick = {
                                    menuOpen = false
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, currentUrl)
                                    }
                                    context.startActivity(Intent.createChooser(send, null))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Copy link") },
                                enabled = currentUrl.isNotEmpty(),
                                onClick = {
                                    menuOpen = false
                                    clipboard.setText(AnnotatedString(currentUrl))
                                    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(if (desktopMode) "Mobile site" else "Desktop site")
                                },
                                onClick = {
                                    menuOpen = false
                                    desktopMode = !desktopMode
                                    webView.settings.userAgentString =
                                        if (desktopMode) DESKTOP_UA else null
                                    if (currentUrl.isNotEmpty()) webView.reload()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun displayHost(url: String): String {
    if (url.isEmpty() || url == "about:blank") return "Search or enter website"
    val host = Uri.parse(url).host
    return host?.removePrefix("www.") ?: url
}
