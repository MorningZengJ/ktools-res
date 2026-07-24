package com.morningzeng.ktools.ui.view.tmdb

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.morningzeng.ktools.R
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.ui.navigation.LocalNavController
import com.morningzeng.ktools.ui.navigation.Route
import com.morningzeng.ktools.ui.theme.Dimens
import com.morningzeng.ktools.utils.Logger
import com.morningzeng.ktools.vm.TmdbLoginViewModel

/**
 * TMDB OAuth 授权页面
 *
 * 使用 WebView 加载 TMDB 授权页，用户登录并授权后，
 * WebView 会重定向到 ktools://tmdb-auth?request_token=xxx，
 * 拦截此 URL 并提取 request_token 交给 ViewModel 交换 access_token。
 *
 * @author Morning Zeng
 * @since 2026-07-20
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TmdbLoginScreen(
    viewModel: TmdbLoginViewModel = hiltViewModel(),
) {
    val approvalUrl by viewModel.approvalUrl.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val navController = LocalNavController.current

    var pageLoading by remember { mutableStateOf(false) }
    var webView: WebView? by remember { mutableStateOf(null) }

    DisposableEffect(Unit) {
        onDispose {
            webView?.apply {
                stopLoading()
                removeAllViews()
                destroy()
            }
        }
    }

    // 首次进入时触发 request_token 请求
    LaunchedEffect(Unit) {
        viewModel.createRequestToken()
    }

    // 监听登录成功一次性事件
    LaunchedEffect(Unit) {
        viewModel.loginSuccess.collect {
            navController.previousBackStackEntry
                ?.savedStateHandle
                ?.set(Route.TmdbLogin.LOGIN_RESULT_KEY, true)
            navController.navigateUp()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.tmdb_login_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            approvalUrl?.let { url ->
                AndroidView(
                    factory = { context ->
                        WebView(context).also { wv ->
                            webView = wv
                            wv.settings.javaScriptEnabled = true
                            wv.settings.domStorageEnabled = true
                            wv.webViewClient = object : WebViewClient() {

                                override fun onPageFinished(view: WebView?, pageUrl: String?) {
                                    super.onPageFinished(view, pageUrl)
                                    pageLoading = false
                                }

                                @SuppressLint("QueryPermissionsNeeded")
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    loadUrl: String?
                                ): Boolean {
                                    val urlStr = loadUrl ?: return false
                                    if (urlStr.startsWith("${Constants.Tmdb.AUTH_REDIRECT_SCHEME}://")) {
                                        // 拦截授权回调，提取 request_token
                                        try {
                                            val uri = android.net.Uri.parse(urlStr)
                                            val requestToken = uri.getQueryParameter("request_token")
                                            val denied = uri.getQueryParameter("denied")
                                            when {
                                                denied != null -> {
                                                    Logger.w(TAG, "User denied TMDB authorization: $denied")
                                                }
                                                !requestToken.isNullOrBlank() -> {
                                                    Logger.d(TAG, "TMDB request_token received, exchanging...")
                                                    viewModel.onRequestTokenReceived(requestToken)
                                                }
                                            }
                                        } catch (e: Exception) {
                                            Logger.e(TAG, "Failed to parse TMDB redirect URI", e)
                                        }
                                        return true
                                    }
                                    return false
                                }
                            }
                            wv.loadUrl(url)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                )
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.tmdb_login_processing),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            errorMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(Dimens.spacingMd),
                )
            }

            if (pageLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TmdbLoginScreenPreview() {
    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "TMDB Login Screen Preview",
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

private const val TAG = "TmdbLoginView"
