package com.example.adblockbrowser.ui

import android.annotation.SuppressLint
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.adblockbrowser.UrlResolver

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserApp() {
    val context = LocalContext.current

    // true: ホーム画面を表示中 / false: WebView（Webページ）を表示中
    val showHome = remember { mutableStateOf(true) }
    // WebViewに一度でもページを読み込んだか
    val hasPage = remember { mutableStateOf(false) }
    // WebView内の履歴で戻れる / 進めるか
    val canGoBackInWeb = remember { mutableStateOf(false) }
    val canGoForwardInWeb = remember { mutableStateOf(false) }
    // ホームから新しく開いたとき、古い履歴を消すための印
    val clearHistoryPending = remember { mutableStateOf(false) }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.setSupportMultipleWindows(false)
            setBackgroundColor(android.graphics.Color.BLACK)

            webViewClient = object : WebViewClient() {
                // http / https 以外（intent: や mailto: など）は Phase 2 では開かない
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val scheme = request.url.scheme?.lowercase()
                    return scheme != "http" && scheme != "https"
                }

                override fun doUpdateVisitedHistory(
                    view: WebView,
                    url: String?,
                    isReload: Boolean
                ) {
                    canGoBackInWeb.value = view.canGoBack()
                    canGoForwardInWeb.value = view.canGoForward()
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    if (clearHistoryPending.value) {
                        clearHistoryPending.value = false
                        view.clearHistory()
                    }
                    canGoBackInWeb.value = view.canGoBack()
                    canGoForwardInWeb.value = view.canGoForward()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { webView.destroy() }
    }

    // ホームから検索語やURLを開く
    fun openInput(input: String) {
        val url = UrlResolver.resolve(input) ?: return
        if (hasPage.value) clearHistoryPending.value = true
        hasPage.value = true
        showHome.value = false
        webView.loadUrl(url)
    }

    fun goBack() {
        if (showHome.value) return
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            // 最初のページで戻る → ホームへ（WebViewのページは残す）
            showHome.value = true
        }
    }

    fun goForward() {
        if (showHome.value) {
            // ホームから進む → 元のページへ戻る
            if (hasPage.value) showHome.value = false
        } else if (webView.canGoForward()) {
            webView.goForward()
        }
    }

    fun goHome() {
        showHome.value = true
    }

    fun showPhase3Message() {
        Toast.makeText(context, "Phase 3で実装", Toast.LENGTH_SHORT).show()
    }

    // 端末の戻るボタン／ジェスチャーもアプリの「戻る」と同じ動きにする
    BackHandler(enabled = !showHome.value) { goBack() }

    val backEnabled = !showHome.value
    val forwardEnabled =
        if (showHome.value) hasPage.value else canGoForwardInWeb.value

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                NavItem(
                    label = "戻る",
                    enabled = backEnabled,
                    onClick = { goBack() }
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る") }

                NavItem(
                    label = "進む",
                    enabled = forwardEnabled,
                    onClick = { goForward() }
                ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "進む") }

                NavItem(
                    label = "ホーム",
                    enabled = true,
                    onClick = { goHome() }
                ) { Icon(Icons.Filled.Home, contentDescription = "ホーム") }

                NavItem(
                    label = "タブ",
                    enabled = true,
                    onClick = { showPhase3Message() }
                ) { TabCountIcon() }

                NavItem(
                    label = "メニュー",
                    enabled = true,
                    onClick = { showPhase3Message() }
                ) { Icon(Icons.Filled.Menu, contentDescription = "メニュー") }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // WebViewは常に画面の下に置き、ホーム表示中は見えなくするだけにする
            // （作り直さないので、回転してもページが消えない）
            AndroidView(
                factory = { webView },
                modifier = Modifier.fillMaxSize(),
                update = { view ->
                    view.visibility = if (showHome.value) View.INVISIBLE else View.VISIBLE
                }
            )

            if (showHome.value) {
                HomeScreen(
                    onSearch = { openInput(it) },
                    onOpenUrl = { openInput(it) }
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    NavigationBarItem(
        selected = false,
        onClick = onClick,
        enabled = enabled,
        icon = icon,
        label = { Text(label, fontSize = 11.sp) },
        alwaysShowLabel = true
    )
}

/** タブ一覧ボタンの絵（四角の中に数字）。Phase 2では常に「1」。 */
@Composable
private fun TabCountIcon() {
    Box(
        modifier = Modifier
            .size(22.dp)
            .border(2.dp, LocalContentColor.current, RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "1", fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
