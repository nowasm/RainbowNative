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
 * Bridge for Unity engine integration.
 *
 * Unity calls these static Java methods via AndroidJavaClass:
 *   AndroidJavaClass bridge = new AndroidJavaClass("com.aspect.rainbownative.bridge.UnityBridge");
 *   bridge.CallStatic("handleRequest", jsonString);
 *
 * Responses are sent back via UnitySendMessage:
 *   UnitySendMessage("RainbowNativeReceiver", "OnWalletResponse", jsonString);
 *   UnitySendMessage("RainbowNativeReceiver", "OnWalletEvent", jsonString);
 *
 * The Unity side should have a GameObject named "RainbowNativeReceiver" with a script
 * containing OnWalletResponse(string) and OnWalletEvent(string) methods.
 */
object UnityBridge {

    private const val TAG = "RN_UnityBridge"
    private const val UNITY_RECEIVER = "RainbowNativeReceiver"
    private const val METHOD_RESPONSE = "OnWalletResponse"
    private const val METHOD_EVENT = "OnWalletEvent"

    @Volatile
    private var unityPlayerClass: Class<*>? = null

    /**
     * Handle a request from Unity. The JSON format follows BridgeProtocol.
     *
     * Called from Unity C#:
     *   bridge.CallStatic("handleRequest", "{\"requestId\":\"r1\",\"method\":\"connect\",\"params\":{}}");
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
        val activity = getUnityActivity()
        if (activity == null) {
            sendError(request.requestId, request.method, "Unity activity not found")
            return
        }

        val config = RainbowConfig(
            projectId = request.params.optString("projectId", ""),
            appName = request.params.optString("appName", "Unity Game"),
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
                sendResponse(
                    request.requestId,
                    request.method,
                    BridgeProtocol.accountToJson(result)
                )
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
                sendResponse(
                    request.requestId,
                    request.method,
                    JSONObject().put("signature", result)
                )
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
                sendResponse(
                    request.requestId,
                    request.method,
                    JSONObject().put("txHash", result)
                )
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

    // --- Unity communication ---

    private fun sendResponse(requestId: String, method: String, result: JSONObject) {
        val json = BridgeProtocol.buildResponse(requestId, method, result)
        unitySendMessage(METHOD_RESPONSE, json)
    }

    private fun sendError(requestId: String, method: String, error: String) {
        val json = BridgeProtocol.buildErrorResponse(requestId, method, error)
        unitySendMessage(METHOD_RESPONSE, json)
    }

    private fun sendEvent(event: String, data: JSONObject) {
        val json = BridgeProtocol.buildEvent(event, data)
        unitySendMessage(METHOD_EVENT, json)
    }

    /**
     * Call UnitySendMessage via reflection.
     * This avoids a compile-time dependency on Unity's classes.jar.
     */
    private fun unitySendMessage(methodName: String, message: String) {
        try {
            val playerClass = unityPlayerClass ?: Class.forName("com.unity3d.player.UnityPlayer")
            unityPlayerClass = playerClass

            val method = playerClass.getMethod(
                "UnitySendMessage",
                String::class.java,
                String::class.java,
                String::class.java
            )
            method.invoke(null, UNITY_RECEIVER, methodName, message)
        } catch (e: Exception) {
            Log.e(TAG, "UnitySendMessage failed", e)
        }
    }

    /**
     * Get Unity's current activity via reflection.
     */
    private fun getUnityActivity(): Activity? {
        return try {
            val playerClass = unityPlayerClass ?: Class.forName("com.unity3d.player.UnityPlayer")
            unityPlayerClass = playerClass
            val field = playerClass.getField("currentActivity")
            field.get(null) as? Activity
        } catch (e: Exception) {
            Log.e(TAG, "getUnityActivity failed", e)
            null
        }
    }
}
