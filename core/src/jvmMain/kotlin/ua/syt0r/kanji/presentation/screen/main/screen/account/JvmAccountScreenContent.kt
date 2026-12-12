package ua.syt0r.kanji.presentation.screen.main.screen.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalUriHandler
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ua.syt0r.kanji.core.AccountManager
import ua.syt0r.kanji.core.AccountState
import ua.syt0r.kanji.core.ApiRequestIssue
import ua.syt0r.kanji.core.SubscriptionInfo
import ua.syt0r.kanji.core.logger.Logger
import ua.syt0r.kanji.presentation.getMultiplatformViewModel
import ua.syt0r.kanji.presentation.screen.main.MainNavigationState
import ua.syt0r.kanji.presentation.screen.main.screen.account.JvmAccountScreenContract.ScreenState
import java.net.InetSocketAddress
import java.util.concurrent.Executors

object JvmAccountScreenContent : AccountScreenContract.Content {

    @Composable
    override fun invoke(
        state: MainNavigationState,
        data: AccountScreenContract.ScreenData?
    ) {

        val viewModel = getMultiplatformViewModel<JvmAccountScreenContract.ViewModel>()
        val uriHandler = LocalUriHandler.current

        LaunchedEffect(Unit) {
            viewModel.state.filterIsInstance<ScreenState.WaitingForSignIn>()
                .onEach { uriHandler.openUri(AccountScreenContract.serverAuthUrl(it.serverPort)) }
                .collect()
        }

        AccountScreenUI(
            state = viewModel.state.collectAsState(),
            onUpClick = { state.navigateBack() },
            signIn = { viewModel.signIn() },
            signOut = { viewModel.signOut() },
            refresh = { viewModel.refresh() }
        )
    }

}

interface JvmAccountScreenContract {

    interface ViewModel {
        val state: StateFlow<ScreenState>
        fun signIn()
        fun signOut()
        fun refresh()
    }

    sealed interface ScreenState {
        object SignedOut : ScreenState
        object StartingSever : ScreenState
        data class WaitingForSignIn(val serverPort: Int) : ScreenState
        object LoadingUserData : ScreenState

        data class Loaded(
            val email: String,
            val subscriptionInfo: SubscriptionInfo,
            val issue: ApiRequestIssue?
        ) : ScreenState

        data class Error(
            val issue: ApiRequestIssue
        ) : ScreenState

    }

}

@Composable
fun AccountScreenUI(
    state: State<ScreenState>,
    onUpClick: () -> Unit,
    signIn: () -> Unit,
    signOut: () -> Unit,
    refresh: () -> Unit
) {

    AccountScreenContainer(
        state = state,
        onUpClick = onUpClick
    ) { screenState ->

        when (screenState) {
            ScreenState.SignedOut -> {
                AccountScreenSignedOut(
                    startSignIn = signIn
                )
            }

            ScreenState.StartingSever,
            is ScreenState.WaitingForSignIn,
            ScreenState.LoadingUserData -> {
                AccountScreenLoading()
            }

            is ScreenState.Loaded -> {
                AccountScreenSignedIn(
                    email = screenState.email,
                    subscriptionInfo = screenState.subscriptionInfo,
                    issue = screenState.issue,
                    refresh = refresh,
                    signOut = signOut,
                    signIn = signIn
                )
            }

            is ScreenState.Error -> {
                AccountScreenError(
                    issue = screenState.issue,
                    startSignIn = signIn
                )
            }
        }

    }

}

class JvmAccountScreenViewModel(
    private val coroutineScope: CoroutineScope,
    private val accountManager: AccountManager,
    private val serverCleanupScope: CoroutineScope = CoroutineScope(Dispatchers.IO),
) : JvmAccountScreenContract.ViewModel {

    @Serializable
    private data class ApiSignInData(
        val refreshToken: String,
        val idToken: String
    )

    private val _state = MutableStateFlow<ScreenState>(ScreenState.LoadingUserData)
    override val state: StateFlow<ScreenState> = _state

    init {

        accountManager.state
            .onEach {
                _state.value = when (it) {
                    AccountState.Loading -> ScreenState.LoadingUserData
                    AccountState.LoggedOut -> ScreenState.SignedOut
                    is AccountState.LoggedIn -> ScreenState.Loaded(
                        email = it.email,
                        subscriptionInfo = it.subscriptionInfo,
                        issue = it.issue
                    )

                    is AccountState.Error -> ScreenState.Error(it.issue)
                }
            }
            .launchIn(coroutineScope)

    }

    override fun signIn() {
        _state.value = ScreenState.StartingSever

        coroutineScope.launch {
            val signInDataResult = receiveSignInData(
                onServerStarted = { _state.value = ScreenState.WaitingForSignIn(it) }
            ).await()
            when {
                signInDataResult.isSuccess -> {
                    val data = signInDataResult.getOrThrow()
                    accountManager.signIn(data.refreshToken, data.idToken)
                }

                else -> {
                    _state.value = ScreenState.Error(
                        ApiRequestIssue.Other(signInDataResult.exceptionOrNull()!!)
                    )
                }
            }

        }
    }

    override fun signOut() {
        accountManager.signOut()
    }

    override fun refresh() {
        accountManager.refreshUserData()
    }

    private fun receiveSignInData(
        onServerStarted: (port: Int) -> Unit
    ): Deferred<Result<ApiSignInData>> {
        val completable = CompletableDeferred<Result<ApiSignInData>>()

        // Loopback-only: the callback server must not be reachable from the network.
        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "signin-callback").apply { isDaemon = true }
        }
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = executor

        server.createContext("/") { exchange ->
            when (exchange.requestMethod) {

                "OPTIONS" -> {
                    // CORS preflight from the account web page.
                    exchange.responseHeaders.add("Access-Control-Allow-Origin", "*")
                    exchange.responseHeaders.add("Access-Control-Allow-Methods", "POST")
                    exchange.requestHeaders.getFirst("Access-Control-Request-Headers")
                        ?.let { exchange.responseHeaders.add("Access-Control-Allow-Headers", it) }
                    exchange.responseHeaders.add("Access-Control-Max-Age", "86400")
                    exchange.sendResponseHeaders(204, -1)
                    exchange.close()
                }

                "POST" -> {
                    // Browsers always send Origin on cross-origin POSTs, so this rejects callbacks from any other page.
                    val origin = exchange.requestHeaders.getFirst("Origin")
                    if (origin != ExpectedCallbackOrigin) {
                        Logger.d("Rejected sign-in callback from origin[$origin]")
                        exchange.sendResponseHeaders(403, -1)
                        exchange.close()
                        return@createContext
                    }

                    runCatching {
                        val body = exchange.requestBody.readBytes().decodeToString()
                        val data = Json.decodeFromString<ApiSignInData>(body)

                        exchange.responseHeaders.add("Access-Control-Allow-Origin", "*")
                        exchange.sendResponseHeaders(200, -1)
                        exchange.close()

                        completable.complete(Result.success(data))
                    }.getOrElse {
                        Logger.d("Sign-in callback error[$it]")
                        exchange.sendResponseHeaders(400, -1)
                        exchange.close()
                        completable.complete(Result.failure(it))
                    }
                }

                else -> {
                    exchange.sendResponseHeaders(405, -1)
                    exchange.close()
                }
            }
        }

        val deferred = coroutineScope.async {
            Logger.d("Starting auth server")
            server.start()

            val port = server.address.port
            onServerStarted(port)

            val timeoutJob = launch {
                delay(SignInCallbackTimeout)
                if (!completable.isCompleted) {
                    Logger.d("Auth server timed out")
                    completable.complete(Result.failure(SignInTimeoutException()))
                }
            }

            val result = completable.await()
            timeoutJob.cancel()
            result
        }

        deferred.invokeOnCompletion {
            serverCleanupScope.launch {
                Logger.d("Stopping auth server")
                server.stop(0)
                executor.shutdown()
            }
        }

        return deferred
    }

    private companion object {
        val ExpectedCallbackOrigin: String = run {
            val uri = java.net.URI(AccountScreenContract.ACCOUNT_WEB_PAGE_URL)
            "${uri.scheme}://${uri.host}"
        }

        const val SignInCallbackTimeout = 5 * 60 * 1000L
    }

    private class SignInTimeoutException : Exception("Sign-in timed out, please try again")

}