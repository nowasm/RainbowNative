package com.aspect.rainbownative

import android.app.Activity
import android.app.Application
import android.util.Log
import com.aspect.rainbownative.core.DeepLinkDispatcher
import com.aspect.rainbownative.core.SessionManager
import com.aspect.rainbownative.core.SessionStorage
import com.aspect.rainbownative.model.Account
import com.aspect.rainbownative.wallet.WalletInfo

/**
 * RainbowNative - Main entry point for the wallet connection SDK.
 *
 * A lightweight wallet connection library for native Android apps and game engines
 * (Unity, Cocos Creator, etc.). Uses WalletConnect Sign protocol to connect to
 * OKX, Trust Wallet, and Coinbase wallets.
 *
 * Usage:
 * ```
 * // 1. Initialize (once on app start)
 * RainbowNative.init(activity, RainbowConfig(
 *     projectId = "your_reown_project_id",
 *     appName = "My Game"
 * ))
 *
 * // 2. Connect wallet (shows bottom sheet)
 * RainbowNative.connect(object : RainbowCallback<Account> {
 *     override fun onSuccess(result: Account) { /* connected */ }
 *     override fun onError(error: String) { /* failed */ }
 * })
 *
 * // 3. Sign message
 * RainbowNative.signMessage("Hello Web3", callback)
 *
 * // 4. Send transaction
 * RainbowNative.sendTransaction("0xTo...", "0x0", "0x", callback)
 * ```
 */
object RainbowNative {

    private const val TAG = "RainbowNative"
    const val VERSION = "1.0.0"

    private var sessionManager: SessionManager? = null
    private var storage: SessionStorage? = null
    private var config: RainbowConfig? = null

    @Volatile
    private var activity: Activity? = null

    @Volatile
    var isInitialized: Boolean = false
        private set

    // Event listeners for external consumers
    var onAccountChanged: ((Account?) -> Unit)? = null
        set(value) {
            field = value
            sessionManager?.onAccountChanged = value
        }

    var onDisconnected: (() -> Unit)? = null
        set(value) {
            field = value
            sessionManager?.onDisconnected = value
        }

    var onError: ((String) -> Unit)? = null
        set(value) {
            field = value
            sessionManager?.onError = value
        }

    /**
     * Initialize the SDK. Must be called once before any other methods.
     *
     * @param activity Current Android activity
     * @param config SDK configuration including projectId and app metadata
     * @param callback Optional callback for init result
     */
    @JvmStatic
    fun init(
        activity: Activity,
        config: RainbowConfig,
        callback: RainbowCallback<Boolean>? = null
    ) {
        if (isInitialized) {
            Log.w(TAG, "Already initialized")
            callback?.onSuccess(true)
            return
        }

        this.activity = activity
        this.config = config

        val application = activity.application
        storage = SessionStorage(application)
        val sm = SessionManager(storage!!)
        sessionManager = sm

        // Wire up event listeners
        sm.onAccountChanged = onAccountChanged
        sm.onDisconnected = onDisconnected
        sm.onError = onError

        // When pairing URI is ready, launch the wallet via deep link
        sm.onPairingUriReady = { uri, walletInfo ->
            val ctx = this.activity ?: application
            activity.runOnUiThread {
                DeepLinkDispatcher.launchWallet(ctx, walletInfo, uri)
            }
        }

        val wrappedCallback = object : RainbowCallback<Boolean> {
            override fun onSuccess(result: Boolean) {
                isInitialized = true
                Log.d(TAG, "RainbowNative initialized successfully")
                callback?.onSuccess(true)
            }

            override fun onError(error: String) {
                Log.e(TAG, "Init failed: $error")
                callback?.onError(error)
            }
        }

        sm.init(application, config, wrappedCallback)
    }

    /**
     * Connect to a wallet. If walletInfo is provided, connects directly.
     * Otherwise, call [showWalletSelector] to let the user choose.
     *
     * @param walletInfo Optional specific wallet to connect to
     * @param callback Result callback with Account info
     */
    @JvmStatic
    fun connect(walletInfo: WalletInfo, callback: RainbowCallback<Account>) {
        checkInitialized()

        // Store the wallet ID for session persistence
        storage?.connectedWalletId = walletInfo.id

        sessionManager?.createPairing(walletInfo, callback)
    }

    /**
     * Show the wallet selector bottom sheet and connect.
     * The bottom sheet will display available wallets and handle the connection flow.
     *
     * @param callback Result callback with Account info
     */
    @JvmStatic
    fun showWalletSelector(callback: RainbowCallback<Account>) {
        checkInitialized()
        val act = activity
        if (act == null) {
            callback.onError("Activity not available")
            return
        }

        // The UI layer (WalletBottomSheet) will call connect(walletInfo, callback)
        // after the user selects a wallet.
        try {
            val fragmentActivity = act as? androidx.fragment.app.FragmentActivity
            if (fragmentActivity == null) {
                callback.onError("Activity must be a FragmentActivity to show bottom sheet")
                return
            }

            val bottomSheet = com.aspect.rainbownative.ui.WalletBottomSheet.newInstance()
            bottomSheet.connectCallback = callback
            bottomSheet.show(fragmentActivity.supportFragmentManager, "WalletBottomSheet")
        } catch (e: Exception) {
            Log.e(TAG, "showWalletSelector failed", e)
            callback.onError("Failed to show wallet selector: ${e.message}")
        }
    }

    /**
     * Disconnect the current wallet session.
     */
    @JvmStatic
    fun disconnect(callback: RainbowCallback<Boolean>? = null) {
        sessionManager?.disconnect(callback)
    }

    /**
     * Get the currently connected account, or null if not connected.
     */
    @JvmStatic
    fun getAccount(): Account? = sessionManager?.getAccount()

    /**
     * Check if a wallet is currently connected.
     */
    @JvmStatic
    fun isConnected(): Boolean = sessionManager?.getAccount() != null

    /**
     * Sign a message using personal_sign.
     *
     * @param message The message to sign (plain text, will be hex-encoded)
     * @param callback Result callback with the signature hex string
     */
    @JvmStatic
    fun signMessage(message: String, callback: RainbowCallback<String>) {
        checkInitialized()
        sessionManager?.signMessage(message, callback)
            ?: callback.onError("Not initialized")
    }

    /**
     * Send an Ethereum transaction.
     *
     * @param to Recipient address
     * @param value Value in hex (e.g. "0x0")
     * @param data Transaction data in hex (e.g. "0x")
     * @param callback Result callback with the transaction hash
     */
    @JvmStatic
    fun sendTransaction(
        to: String,
        value: String,
        data: String,
        callback: RainbowCallback<String>
    ) {
        checkInitialized()
        sessionManager?.sendTransaction(to, value, data, callback)
            ?: callback.onError("Not initialized")
    }

    /**
     * Update the activity reference (call when activity changes).
     */
    @JvmStatic
    fun setActivity(activity: Activity) {
        this.activity = activity
    }

    /**
     * Get the current config.
     */
    fun getConfig(): RainbowConfig? = config

    /**
     * Clean up resources.
     */
    @JvmStatic
    fun destroy() {
        sessionManager?.destroy()
        sessionManager = null
        storage = null
        activity = null
        config = null
        isInitialized = false
    }

    internal fun getSessionManager(): SessionManager? = sessionManager

    private fun checkInitialized() {
        if (!isInitialized) {
            throw IllegalStateException("RainbowNative not initialized. Call RainbowNative.init() first.")
        }
    }
}
