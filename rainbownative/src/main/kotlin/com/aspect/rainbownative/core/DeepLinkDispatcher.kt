package com.aspect.rainbownative.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.aspect.rainbownative.wallet.WalletDetector
import com.aspect.rainbownative.wallet.WalletInfo

/**
 * Dispatches deep links to wallet apps for WalletConnect session establishment.
 */
object DeepLinkDispatcher {

    private const val TAG = "RN_DeepLink"

    /**
     * Launch a wallet app with the WalletConnect URI via deep link.
     *
     * @param context Android context
     * @param walletInfo Target wallet configuration
     * @param wcUri WalletConnect pairing URI
     * @return true if the wallet was launched, false if not installed or failed
     */
    fun launchWallet(context: Context, walletInfo: WalletInfo, wcUri: String): Boolean {
        if (!WalletDetector.isInstalled(context, walletInfo)) {
            Log.w(TAG, "${walletInfo.name} is not installed")
            return false
        }

        return try {
            val deepLink = walletInfo.buildWcDeepLink(wcUri)
            Log.d(TAG, "Launching ${walletInfo.name}: $deepLink")

            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                // Set the package to ensure we launch the correct app
                setPackage(walletInfo.packageName)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch ${walletInfo.name}", e)
            // Fallback: try without package restriction
            try {
                val deepLink = walletInfo.buildWcDeepLink(wcUri)
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            } catch (e2: Exception) {
                Log.e(TAG, "Fallback launch also failed", e2)
                false
            }
        }
    }

    /**
     * Open the wallet's download page (Play Store or website).
     */
    fun openDownloadPage(context: Context, walletInfo: WalletInfo) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(walletInfo.downloadUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open download page for ${walletInfo.name}", e)
        }
    }
}
