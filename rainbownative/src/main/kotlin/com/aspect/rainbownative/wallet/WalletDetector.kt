package com.aspect.rainbownative.wallet

import android.content.Context
import android.content.pm.PackageManager

/**
 * Utility to detect which wallet apps are installed on the device.
 */
object WalletDetector {

    /**
     * Check if a specific wallet app is installed.
     */
    fun isInstalled(context: Context, wallet: WalletInfo): Boolean {
        return try {
            context.packageManager.getPackageInfo(wallet.packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    /**
     * Get list of all supported wallets with their installation status.
     */
    fun getWalletsWithStatus(context: Context): List<Pair<WalletInfo, Boolean>> {
        return WalletRegistry.allWallets.map { wallet ->
            wallet to isInstalled(context, wallet)
        }
    }

    /**
     * Get only installed wallets.
     */
    fun getInstalledWallets(context: Context): List<WalletInfo> {
        return WalletRegistry.allWallets.filter { isInstalled(context, it) }
    }
}
