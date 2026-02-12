package com.aspect.rainbownative.core

import android.app.Application
import android.util.Log
import com.aspect.rainbownative.RainbowCallback
import com.aspect.rainbownative.RainbowConfig
import com.aspect.rainbownative.model.Account
import com.aspect.rainbownative.model.Chain
import com.aspect.rainbownative.wallet.WalletInfo
import com.reown.android.Core
import com.reown.android.CoreClient
import com.reown.android.relay.ConnectionType
import com.reown.sign.client.Sign
import com.reown.sign.client.SignClient
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

/**
 * Manages WalletConnect Sign sessions.
 * Handles initialization, pairing, session lifecycle, signing, and transactions.
 */
class SessionManager(
    private val storage: SessionStorage
) {
    companion object {
        private const val TAG = "RN_SessionManager"
    }

    @Volatile
    var initialized = false
        private set

    private var config: RainbowConfig? = null
    private var currentAccount: Account? = null

    // Callbacks
    private var connectCallback: RainbowCallback<Account>? = null
    private var signCallback: RainbowCallback<String>? = null
    private var txCallback: RainbowCallback<String>? = null

    // Event listeners
    var onAccountChanged: ((Account?) -> Unit)? = null
    var onDisconnected: (() -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    /**
     * Initialize the WalletConnect Sign client.
     */
    fun init(application: Application, config: RainbowConfig, callback: RainbowCallback<Boolean>) {
        if (initialized) {
            callback.onSuccess(true)
            return
        }
        this.config = config

        try {
            val metaData = Core.Model.AppMetaData(
                name = config.appName,
                description = config.appDescription,
                url = config.appUrl,
                icons = if (config.appIcon.isNotEmpty()) listOf(config.appIcon) else listOf("https://avatars.githubusercontent.com/u/179229932"),
                redirect = "${config.redirectScheme}://callback"
            )

            CoreClient.initialize(
                projectId = config.projectId,
                connectionType = ConnectionType.AUTOMATIC,
                application = application,
                metaData = metaData,
                onError = { error ->
                    Log.e(TAG, "CoreClient init error", error.throwable)
                    callback.onError("CoreClient init failed: ${error.throwable.message}")
                }
            )

            val initParams = Sign.Params.Init(core = CoreClient)
            SignClient.initialize(initParams) { error ->
                Log.e(TAG, "SignClient init error", error.throwable)
                callback.onError("SignClient init failed: ${error.throwable.message}")
            }

            SignClient.setDappDelegate(dappDelegate)

            initialized = true

            // Restore session if exists
            restoreSession()

            callback.onSuccess(true)

        } catch (e: Exception) {
            Log.e(TAG, "init failed", e)
            callback.onError("Init failed: ${e.message}")
        }
    }

    /**
     * Create a pairing and return the WC URI for deep linking.
     * The caller is responsible for launching the wallet app with this URI.
     */
    fun createPairing(walletInfo: WalletInfo, callback: RainbowCallback<Account>) {
        if (!initialized) {
            callback.onError("Not initialized")
            return
        }
        this.connectCallback = callback

        try {
            val chains = config?.chains ?: listOf(Chain.ETHEREUM)
            val chainIds = chains.map { it.caip2 }
            val methods = listOf(
                "personal_sign",
                "eth_signTypedData",
                "eth_signTypedData_v4",
                "eth_sendTransaction",
                "eth_sign",
                "wallet_switchEthereumChain",
                "wallet_addEthereumChain"
            )
            val events = listOf("chainChanged", "accountsChanged")

            val requiredNamespaces = mapOf(
                "eip155" to Sign.Model.Namespace.Proposal(
                    chains = chainIds,
                    methods = methods,
                    events = events
                )
            )

            val optionalNamespaces = mapOf(
                "eip155" to Sign.Model.Namespace.Proposal(
                    chains = chainIds,
                    methods = methods + listOf("eth_requestAccounts", "eth_chainId", "wallet_watchAsset"),
                    events = events
                )
            )

            val pairing = CoreClient.Pairing.create() ?: run {
                callback.onError("Failed to create pairing")
                return
            }

            storage.pairingTopic = pairing.topic

            val connectParams = Sign.Params.Connect(
                namespaces = requiredNamespaces,
                optionalNamespaces = optionalNamespaces,
                pairing = pairing
            )

            SignClient.connect(
                connect = connectParams,
                onSuccess = { url ->
                    Log.d(TAG, "Connect request sent, URI: $url")
                    // Now that the connect request is registered, launch the wallet via deep link
                    onPairingUriReady?.invoke(pairing.uri, walletInfo)
                },
                onError = { error ->
                    Log.e(TAG, "Connect error", error.throwable)
                    connectCallback?.onError("Connect failed: ${error.throwable.message}")
                    connectCallback = null
                }
            )

        } catch (e: Exception) {
            Log.e(TAG, "createPairing failed", e)
            callback.onError("Pairing failed: ${e.message}")
            connectCallback = null
        }
    }

    /** Callback for when pairing URI is ready to be dispatched via deep link */
    var onPairingUriReady: ((uri: String, wallet: WalletInfo) -> Unit)? = null

    /**
     * Disconnect the current session.
     */
    fun disconnect(callback: RainbowCallback<Boolean>? = null) {
        val topic = storage.sessionTopic
        if (topic == null) {
            currentAccount = null
            storage.clear()
            callback?.onSuccess(true)
            onDisconnected?.invoke()
            return
        }

        try {
            val disconnectParams = Sign.Params.Disconnect(sessionTopic = topic)
            SignClient.disconnect(
                disconnect = disconnectParams,
                onSuccess = {
                    currentAccount = null
                    storage.clear()
                    callback?.onSuccess(true)
                    onDisconnected?.invoke()
                },
                onError = { error ->
                    Log.e(TAG, "Disconnect error", error.throwable)
                    // Force clear even if WC disconnect fails
                    currentAccount = null
                    storage.clear()
                    callback?.onError("Disconnect error: ${error.throwable.message}")
                    onDisconnected?.invoke()
                }
            )
        } catch (e: Exception) {
            currentAccount = null
            storage.clear()
            callback?.onError("Disconnect failed: ${e.message}")
            onDisconnected?.invoke()
        }
    }

    /**
     * Sign a message using personal_sign.
     */
    fun signMessage(message: String, callback: RainbowCallback<String>) {
        val topic = storage.sessionTopic
        val address = currentAccount?.address
        if (topic == null || address == null) {
            callback.onError("Not connected")
            return
        }

        this.signCallback = callback

        val messageHex = "0x" + message.toByteArray(Charsets.UTF_8)
            .joinToString("") { "%02x".format(it) }

        val params = "[\"$messageHex\",\"$address\"]"
        val chain = currentAccount?.let { "eip155:${it.chainId}" } ?: "eip155:1"

        val request = Sign.Params.Request(
            sessionTopic = topic,
            method = "personal_sign",
            params = params,
            chainId = chain
        )

        SignClient.request(
            request = request,
            onSuccess = { sentRequest ->
                Log.d(TAG, "Sign request sent: ${sentRequest.sessionTopic}")
            },
            onError = { error ->
                Log.e(TAG, "Sign request error", error.throwable)
                signCallback?.onError("Sign request failed: ${error.throwable.message}")
                signCallback = null
            }
        )
    }

    /**
     * Send an Ethereum transaction via eth_sendTransaction.
     */
    fun sendTransaction(
        to: String,
        value: String,
        data: String,
        callback: RainbowCallback<String>
    ) {
        val topic = storage.sessionTopic
        val address = currentAccount?.address
        if (topic == null || address == null) {
            callback.onError("Not connected")
            return
        }

        this.txCallback = callback

        val chain = "eip155:${currentAccount?.chainId ?: 1}"
        val txObject = JSONObject().apply {
            put("from", address)
            put("to", to)
            put("value", value)
            put("data", data)
        }

        val params = "[${txObject}]"

        val request = Sign.Params.Request(
            sessionTopic = topic,
            method = "eth_sendTransaction",
            params = params,
            chainId = chain
        )

        SignClient.request(
            request = request,
            onSuccess = { sentRequest ->
                Log.d(TAG, "Tx request sent: ${sentRequest.sessionTopic}")
            },
            onError = { error ->
                Log.e(TAG, "Tx request error", error.throwable)
                txCallback?.onError("Transaction request failed: ${error.throwable.message}")
                txCallback = null
            }
        )
    }

    /**
     * Get the currently connected account, or null.
     */
    fun getAccount(): Account? = currentAccount

    /**
     * Try to restore a previous session from storage.
     */
    private fun restoreSession() {
        val topic = storage.sessionTopic ?: return
        val address = storage.connectedAddress ?: return
        val chainId = storage.connectedChainId
        val walletId = storage.connectedWalletId ?: ""

        // Verify session still exists in SignClient
        val activeSessions = SignClient.getListOfActiveSessions()
        val sessionExists = activeSessions.any { it.topic == topic }

        if (sessionExists) {
            currentAccount = Account(address, chainId, walletId)
            Log.d(TAG, "Session restored: $address on chain $chainId")
        } else {
            Log.d(TAG, "Stored session no longer active, clearing")
            storage.clear()
        }
    }

    /**
     * Sign client delegate - handles session lifecycle events from wallets.
     */
    private val dappDelegate = object : SignClient.DappDelegate {

        override fun onSessionApproved(approvedSession: Sign.Model.ApprovedSession) {
            Log.d(TAG, "Session approved: ${approvedSession.topic}")

            val account = parseAccountFromSession(approvedSession)
            if (account != null) {
                currentAccount = account
                storage.sessionTopic = approvedSession.topic
                storage.connectedAddress = account.address
                storage.connectedChainId = account.chainId
                // walletId is set by the connect flow

                scope.launch(Dispatchers.Main) {
                    connectCallback?.onSuccess(account)
                    connectCallback = null
                    onAccountChanged?.invoke(account)
                }
            } else {
                scope.launch(Dispatchers.Main) {
                    connectCallback?.onError("Could not parse account from session")
                    connectCallback = null
                }
            }
        }

        override fun onSessionRejected(rejectedSession: Sign.Model.RejectedSession) {
            Log.d(TAG, "Session rejected: ${rejectedSession.reason}")
            scope.launch(Dispatchers.Main) {
                connectCallback?.onError("Session rejected: ${rejectedSession.reason}")
                connectCallback = null
            }
        }

        override fun onSessionUpdate(updatedSession: Sign.Model.UpdatedSession) {
            Log.d(TAG, "Session updated")
        }

        override fun onSessionEvent(sessionEvent: Sign.Model.SessionEvent) {
            Log.d(TAG, "Session event: ${sessionEvent.name}")
            if (sessionEvent.name == "accountsChanged" || sessionEvent.name == "chainChanged") {
                restoreSession()
                scope.launch(Dispatchers.Main) {
                    onAccountChanged?.invoke(currentAccount)
                }
            }
        }

        override fun onSessionDelete(deletedSession: Sign.Model.DeletedSession) {
            Log.d(TAG, "Session deleted")
            currentAccount = null
            storage.clear()
            scope.launch(Dispatchers.Main) {
                onDisconnected?.invoke()
            }
        }

        override fun onSessionExtend(session: Sign.Model.Session) {
            Log.d(TAG, "Session extended")
        }

        override fun onSessionRequestResponse(response: Sign.Model.SessionRequestResponse) {
            Log.d(TAG, "Session request response: ${response.result}")

            scope.launch(Dispatchers.Main) {
                when (val result = response.result) {
                    is Sign.Model.JsonRpcResponse.JsonRpcResult -> {
                        val resultValue = result.result.toString()
                        // Determine which callback to invoke based on the method
                        if (signCallback != null) {
                            signCallback?.onSuccess(resultValue)
                            signCallback = null
                        } else if (txCallback != null) {
                            txCallback?.onSuccess(resultValue)
                            txCallback = null
                        }
                    }
                    is Sign.Model.JsonRpcResponse.JsonRpcError -> {
                        val errorMsg = "${result.code}: ${result.message}"
                        if (signCallback != null) {
                            signCallback?.onError(errorMsg)
                            signCallback = null
                        } else if (txCallback != null) {
                            txCallback?.onError(errorMsg)
                            txCallback = null
                        }
                    }
                }
            }
        }

        override fun onProposalExpired(proposal: Sign.Model.ExpiredProposal) {
            Log.d(TAG, "Proposal expired")
            scope.launch(Dispatchers.Main) {
                connectCallback?.onError("Connection proposal expired")
                connectCallback = null
            }
        }

        override fun onRequestExpired(request: Sign.Model.ExpiredRequest) {
            Log.d(TAG, "Request expired")
            scope.launch(Dispatchers.Main) {
                signCallback?.onError("Request expired")
                signCallback = null
                txCallback?.onError("Request expired")
                txCallback = null
            }
        }

        override fun onConnectionStateChange(state: Sign.Model.ConnectionState) {
            Log.d(TAG, "Connection state: ${state.isAvailable}")
        }

        override fun onError(error: Sign.Model.Error) {
            Log.e(TAG, "SignClient error", error.throwable)
            scope.launch(Dispatchers.Main) {
                onError?.invoke(error.throwable.message ?: "Unknown error")
            }
        }
    }

    /**
     * Parse the first account and chain from an approved session.
     */
    private fun parseAccountFromSession(session: Sign.Model.ApprovedSession): Account? {
        try {
            val namespaces = session.namespaces
            val eip155 = namespaces["eip155"] ?: return null

            // accounts are in format: "eip155:1:0xAddress"
            val firstAccount = eip155.accounts.firstOrNull() ?: return null
            val parts = firstAccount.split(":")
            if (parts.size < 3) return null

            val chainId = parts[1].toLongOrNull() ?: 1L
            val address = parts[2]
            val walletId = storage.connectedWalletId ?: ""

            return Account(address, chainId, walletId)
        } catch (e: Exception) {
            Log.e(TAG, "parseAccountFromSession error", e)
            return null
        }
    }

    fun destroy() {
        scope.cancel()
    }
}
