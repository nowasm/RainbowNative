package com.aspect.rainbownative.bridge

import android.app.Activity
import android.util.Log
import com.aspect.rainbownative.RainbowCallback
import com.aspect.rainbownative.RainbowConfig
import com.aspect.rainbownative.RainbowNative
import com.aspect.rainbownative.model.Account
import com.aspect.rainbownative.wallet.WalletRegistry
import org.json.JSONObject

/**
 * Bridge for Cocos Creator engine integration.
 *
 * Uses JsbBridge for communication:
 *   TypeScript → Kotlin: native.bridge.sendToNative("rainbow", jsonString)
 *   Kotlin → TypeScript: JsbBridge.sendToScript("rainbow", jsonString)
 *
 * Integration steps:
 * 1. Register this bridge in service.json: {"serviceClasses":["com.aspect.rainbownative.bridge.CocosBridge"]}
 * 2. In Cocos TS: native.bridge.sendToNative("rainbow", JSON.stringify({requestId, method, params}))
 * 3. Listen for responses: native.bridge.onNative = (channel, json) => { if(channel === "rainbow") ... }
 *
 * Alternatively, call CocosBridge.init() directly from your Application class and
 * use the static methods.
 */
object CocosBridge {

    private const val TAG = "RN_CocosBridge"
    const val CHANNEL = "rainbow"

    @Volatile
    private var jsbBridgeClass: Class<*>? = null

    @Volatile
    private var cocosHelperClass: Class<*>? = null

    /**
     * Initialize the bridge by registering JsbBridge callback.
     * Call this from your Application's onCreate or a Cocos SDKWrapper service.
     */
    @JvmStatic
    fun init() {
        try {
            val bridge = getJsbBridgeClass() ?: return
            // Create an ICallback implementation
            val callbackInterface = Class.forName("com.cocos.lib.JsbBridge\$ICallback")
            val proxy = java.lang.reflect.Proxy.newProxyInstance(
                callbackInterface.classLoader,
                arrayOf(callbackInterface)
            ) { _, method, args ->
                if (method.name == "onScript") {
                    val channel = args[0] as? String
                    val data = args[1] as? String
                    if (channel == CHANNEL && data != null) {
                        handleRequest(data)
                    }
                }
                null
            }

            val setCallback = bridge.getMethod("setCallback", callbackInterface)
            setCallback.invoke(null, proxy)

            Log.d(TAG, "CocosBridge initialized")
        } catch (e: Exception) {
            Log.e(TAG, "CocosBridge init failed", e)
        }
    }

    /**
     * Handle a request from Cocos Creator. Same JSON protocol as UnityBridge.
     */
    @JvmStatic
    fun handleRequest(requestJson: String) {
        try {
            val request = BridgeProtocol.parseRequest(requestJson)
            Log.d(TAG, "Request: ${request.method} (${request.requestId})")

            when (request.method) {
                BridgeProtocol.METHOD_INIT -> handleInit(request)
                BridgeProtocol.METHOD_CONNECT -> handleConnect(request)
                BridgeProtocol.METHOD_DISCONNECT -> handleDisconnect(request)
                BridgeProtocol.METHOD_GET_STATE -> handleGetState(request)
                BridgeProtocol.METHOD_SIGN_MESSAGE -> handleSignMessage(request)
                BridgeProtocol.METHOD_SEND_TRANSACTION -> handleSendTransaction(request)
                else -> sendError(request.requestId, request.method, "Unknown method: ${request.method}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "handleRequest error", e)
            sendError("", "", "Parse error: ${e.message}")
        }
    }

    private fun handleInit(request: BridgeRequest) {
        val activity = getCocosActivity()
        if (activity == null) {
            sendError(request.requestId, request.method, "Cocos activity not found")
            return
        }

        val config = RainbowConfig(
            projectId = request.params.optString("projectId", ""),
            appName = request.params.optString("appName", "Cocos Game"),
            appDescription = request.params.optString("appDescription", ""),
            appUrl = request.params.optString("appUrl", ""),
            appIcon = request.params.optString("appIcon", ""),
            redirectScheme = request.params.optString("redirectScheme", "rainbownative")
        )

        RainbowNative.init(activity, config, object : RainbowCallback<Boolean> {
            override fun onSuccess(result: Boolean) {
                setupEventListeners()
                sendResponse(request.requestId, request.method, JSONObject().put("success", true))
            }

            override fun onError(error: String) {
                sendError(request.requestId, request.method, error)
            }
        })
    }

    private fun handleConnect(request: BridgeRequest) {
        val walletId = request.params.optString("walletId", "")
        val callback = object : RainbowCallback<Account> {
            override fun onSuccess(result: Account) {
                sendResponse(request.requestId, request.method, BridgeProtocol.accountToJson(result))
            }

            override fun onError(error: String) {
                sendError(request.requestId, request.method, error)
            }
        }

        if (walletId.isNotEmpty()) {
            val wallet = WalletRegistry.findById(walletId)
            if (wallet != null) {
                RainbowNative.connect(wallet, callback)
            } else {
                sendError(request.requestId, request.method, "Unknown wallet: $walletId")
            }
        } else {
            RainbowNative.showWalletSelector(callback)
        }
    }

    private fun handleDisconnect(request: BridgeRequest) {
        RainbowNative.disconnect(object : RainbowCallback<Boolean> {
            override fun onSuccess(result: Boolean) {
                sendResponse(request.requestId, request.method, JSONObject().put("success", true))
            }

            override fun onError(error: String) {
                sendError(request.requestId, request.method, error)
            }
        })
    }

    private fun handleGetState(request: BridgeRequest) {
        val account = RainbowNative.getAccount()
        sendResponse(request.requestId, request.method, BridgeProtocol.buildStateResponse(account))
    }

    private fun handleSignMessage(request: BridgeRequest) {
        val message = request.params.optString("message", "")
        RainbowNative.signMessage(message, object : RainbowCallback<String> {
            override fun onSuccess(result: String) {
                sendResponse(request.requestId, request.method, JSONObject().put("signature", result))
            }

            override fun onError(error: String) {
                sendError(request.requestId, request.method, error)
            }
        })
    }

    private fun handleSendTransaction(request: BridgeRequest) {
        val to = request.params.optString("to", "")
        val value = request.params.optString("value", "0x0")
        val data = request.params.optString("data", "0x")

        RainbowNative.sendTransaction(to, value, data, object : RainbowCallback<String> {
            override fun onSuccess(result: String) {
                sendResponse(request.requestId, request.method, JSONObject().put("txHash", result))
            }

            override fun onError(error: String) {
                sendError(request.requestId, request.method, error)
            }
        })
    }

    private fun setupEventListeners() {
        RainbowNative.onAccountChanged = { account ->
            val data = if (account != null) BridgeProtocol.accountToJson(account) else JSONObject()
            sendEvent(BridgeProtocol.EVENT_ACCOUNT_CHANGED, data)
        }

        RainbowNative.onDisconnected = {
            sendEvent(BridgeProtocol.EVENT_DISCONNECTED, JSONObject())
        }

        RainbowNative.onError = { error ->
            sendEvent(BridgeProtocol.EVENT_ERROR, JSONObject().put("error", error))
        }
    }

    // --- Cocos communication ---

    private fun sendResponse(requestId: String, method: String, result: JSONObject) {
        val json = BridgeProtocol.buildResponse(requestId, method, result)
        sendToScript(json)
    }

    private fun sendError(requestId: String, method: String, error: String) {
        val json = BridgeProtocol.buildErrorResponse(requestId, method, error)
        sendToScript(json)
    }

    private fun sendEvent(event: String, data: JSONObject) {
        val json = BridgeProtocol.buildEvent(event, data)
        sendToScript(json)
    }

    /**
     * Send message to Cocos TypeScript via JsbBridge.
     */
    private fun sendToScript(json: String) {
        try {
            val bridge = getJsbBridgeClass() ?: return
            val sendMethod = bridge.getMethod("sendToScript", String::class.java, String::class.java)
            sendMethod.invoke(null, CHANNEL, json)
        } catch (e: Exception) {
            Log.e(TAG, "sendToScript failed", e)
        }
    }

    /**
     * Run code on Cocos game thread.
     */
    private fun runOnGameThread(runnable: Runnable) {
        try {
            val helper = cocosHelperClass ?: Class.forName("com.cocos.lib.CocosHelper")
            cocosHelperClass = helper
            val method = helper.getMethod("runOnGameThread", Runnable::class.java)
            method.invoke(null, runnable)
        } catch (e: Exception) {
            Log.e(TAG, "runOnGameThread failed", e)
        }
    }

    private fun getJsbBridgeClass(): Class<*>? {
        return try {
            jsbBridgeClass ?: Class.forName("com.cocos.lib.JsbBridge").also { jsbBridgeClass = it }
        } catch (e: ClassNotFoundException) {
            Log.w(TAG, "JsbBridge not found - not running in Cocos Creator")
            null
        }
    }

    private fun getCocosActivity(): Activity? {
        return try {
            val helper = cocosHelperClass ?: Class.forName("com.cocos.lib.CocosHelper")
            cocosHelperClass = helper
            val getActivity = helper.getMethod("getActivity")
            getActivity.invoke(null) as? Activity
        } catch (e: Exception) {
            Log.e(TAG, "getCocosActivity failed", e)
            null
        }
    }
}
