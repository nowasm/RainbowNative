package com.aspect.rainbownative.wallet

import com.aspect.rainbownative.R

/**
 * Registry of built-in supported wallets.
 */
object WalletRegistry {

    val OKX = WalletInfo(
        id = "okx",
        name = "OKX Wallet",
        packageName = "com.okinc.okex.gp",
        deepLinkScheme = "okx://",
        wcDeepLinkPattern = "okx://wallet/wc?uri={uri}",
        iconRes = R.drawable.ic_wallet_okx,
        downloadUrl = "https://play.google.com/store/apps/details?id=com.okinc.okex.gp"
    )

    val TRUST = WalletInfo(
        id = "trust",
        name = "Trust Wallet",
        packageName = "com.wallet.crypto.trustapp",
        deepLinkScheme = "trust://",
        wcDeepLinkPattern = "trust://wc?uri={uri}",
        iconRes = R.drawable.ic_wallet_trust,
        downloadUrl = "https://play.google.com/store/apps/details?id=com.wallet.crypto.trustapp"
    )

    val COINBASE = WalletInfo(
        id = "coinbase",
        name = "Coinbase Wallet",
        packageName = "org.toshi",
        deepLinkScheme = "cbwallet://",
        wcDeepLinkPattern = "cbwallet://wc?uri={uri}",
        iconRes = R.drawable.ic_wallet_coinbase,
        downloadUrl = "https://play.google.com/store/apps/details?id=org.toshi"
    )

    /** All built-in wallets in display order */
    val allWallets: List<WalletInfo> = listOf(OKX, TRUST, COINBASE)

    /** Find wallet by ID */
    fun findById(id: String): WalletInfo? = allWallets.find { it.id == id }
}
