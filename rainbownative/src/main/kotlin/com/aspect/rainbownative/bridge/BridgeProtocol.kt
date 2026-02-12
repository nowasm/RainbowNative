package com.aspect.rainbownative.bridge

import com.aspect.rainbownative.model.Account
import org.json.JSONObject

/**
 * Defines the JSON protocol for communication between game engines and RainbowNative.
 *
 * Request format (Game → SDK):
 * {"requestId":"r1","method":"connect","params":{}}
 * {"requestId":"r2","method":"signMessage","params":{"message":"Hello"}}
 * {"requestId":"r3","method":"sendTransaction","params":{"to":"0x...","value":"0x0","data":"0x"}}
 *
 * Response format (SDK → Game):
 * {"requestId":"r1","method":"connect","result":{"address":"0x...","chainId":1,"walletId":"okx"}}
 * {"requestId":"r2","method":"signMessage","result":{"signature":"0x..."}}
 *
 * Error format (SDK → Game):
 * {"requestId":"r1","method":"connect","error":"User rejected"}
 *
 * Event format (SDK → Game, no requestId):
 * {"event":"accountChanged","data":{"address":"0x...","chainId":56}}
 * {"event":"disconnected","data":{}}
 */
object BridgeProtocol {

    // Methods
    const val METHOD_INIT = "init"
    const val METHOD_CONNECT = "connect"
    const val METHOD_DISCONNECT = "disconnect"
    const val METHOD_GET_STATE = "getState"
    const val METHOD_SIGN_MESSAGE = "signMessage"
    const val METHOD_SEND_TRANSACTION = "sendTransaction"

    // Events
    const val EVENT_ACCOUNT_CHANGED = "accountChanged"
    const val EVENT_DISCONNECTED = "disconnected"
    const val EVENT_ERROR = "error"
    const val EVENT_INITIALIZED = "initialized"

    /**
     * Parse a request JSON string into its components.
     */
    fun parseRequest(json: String): BridgeRequest {
        val obj = JSONObject(json)
        return BridgeRequest(
            requestId = obj.optString("requestId", ""),
            method = obj.optString("method", ""),
            params = obj.optJSONObject("params") ?: JSONObject()
        )
    }

    /**
     * Build a success response JSON.
     */
    fun buildResponse(requestId: String, method: String, result: JSONObject): String {
        val obj = JSONObject().apply {
            put("requestId", requestId)
            put("method", method)
            put("result", result)
        }
        return obj.toString()
    }

    /**
     * Build an error response JSON.
     */
    fun buildErrorResponse(requestId: String, method: String, error: String): String {
        val obj = JSONObject().apply {
            put("requestId", requestId)
            put("method", method)
            put("error", error)
        }
        return obj.toString()
    }

    /**
     * Build an event JSON (no requestId).
     */
    fun buildEvent(event: String, data: JSONObject): String {
        val obj = JSONObject().apply {
            put("event", event)
            put("data", data)
        }
        return obj.toString()
    }

    /**
     * Build account data as JSONObject.
     */
    fun accountToJson(account: Account): JSONObject {
        return JSONObject().apply {
            put("address", account.address)
            put("chainId", account.chainId)
            put("walletId", account.walletId)
        }
    }

    /**
     * Build state response.
     */
    fun buildStateResponse(account: Account?): JSONObject {
        return JSONObject().apply {
            put("isConnected", account != null)
            put("address", account?.address)
            put("chainId", account?.chainId ?: 0)
            put("walletId", account?.walletId)
        }
    }
}

/**
 * Parsed bridge request.
 */
data class BridgeRequest(
    val requestId: String,
    val method: String,
    val params: JSONObject
)
