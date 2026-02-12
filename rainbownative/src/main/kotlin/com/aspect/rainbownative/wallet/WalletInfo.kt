package com.aspect.rainbownative.wallet

import androidx.annotation.DrawableRes

/**
 * Metadata for a supported wallet.
 *
 * @param id Unique wallet identifier
 * @param name Display name of the wallet
 * @param packageName Android package name for installed-check
 * @param deepLinkScheme URL scheme for launching the wallet (e.g. "okx://")
 * @param wcDeepLinkPattern Pattern for WalletConnect deep link.
 *        Use {uri} as placeholder for the encoded WC URI.
 * @param iconRes Drawable resource ID for the wallet icon
 * @param downloadUrl Play Store or website URL to download the wallet
 */
data class WalletInfo(
    val id: String,
    val name: String,
    val packageName: String,
    val deepLinkScheme: String,
    val wcDeepLinkPattern: String,
    @DrawableRes val iconRes: Int,
    val downloadUrl: String = ""
) {
    /**
     * Build the full deep link URL to launch the wallet with a WC URI.
     */
    fun buildWcDeepLink(wcUri: String): String {
        val encodedUri = java.net.URLEncoder.encode(wcUri, "UTF-8")
        return wcDeepLinkPattern.replace("{uri}", encodedUri)
    }
}
