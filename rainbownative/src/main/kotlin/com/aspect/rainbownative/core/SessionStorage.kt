package com.aspect.rainbownative.core

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists WalletConnect session data using SharedPreferences.
 */
class SessionStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var sessionTopic: String?
        get() = prefs.getString(KEY_SESSION_TOPIC, null)
        set(value) = prefs.edit().putString(KEY_SESSION_TOPIC, value).apply()

    var connectedAddress: String?
        get() = prefs.getString(KEY_ADDRESS, null)
        set(value) = prefs.edit().putString(KEY_ADDRESS, value).apply()

    var connectedChainId: Long
        get() = prefs.getLong(KEY_CHAIN_ID, 0)
        set(value) = prefs.edit().putLong(KEY_CHAIN_ID, value).apply()

    var connectedWalletId: String?
        get() = prefs.getString(KEY_WALLET_ID, null)
        set(value) = prefs.edit().putString(KEY_WALLET_ID, value).apply()

    var pairingTopic: String?
        get() = prefs.getString(KEY_PAIRING_TOPIC, null)
        set(value) = prefs.edit().putString(KEY_PAIRING_TOPIC, value).apply()

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun hasSession(): Boolean = sessionTopic != null && connectedAddress != null

    companion object {
        private const val PREFS_NAME = "rainbow_native_session"
        private const val KEY_SESSION_TOPIC = "session_topic"
        private const val KEY_ADDRESS = "address"
        private const val KEY_CHAIN_ID = "chain_id"
        private const val KEY_WALLET_ID = "wallet_id"
        private const val KEY_PAIRING_TOPIC = "pairing_topic"
    }
}
