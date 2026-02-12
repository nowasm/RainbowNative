package com.aspect.rainbownative

import com.aspect.rainbownative.model.Chain

/**
 * Configuration for initializing RainbowNative SDK.
 *
 * @param projectId Reown (WalletConnect) project ID from https://cloud.reown.com
 * @param appName Display name of the DApp
 * @param appDescription Short description of the DApp
 * @param appUrl URL of the DApp website
 * @param appIcon URL of the DApp icon (PNG, 180x180px recommended)
 * @param redirectScheme Custom deep link scheme for WC callbacks (e.g. "mygame")
 * @param chains List of supported chains
 */
data class RainbowConfig(
    val projectId: String,
    val appName: String,
    val appDescription: String = "",
    val appUrl: String = "",
    val appIcon: String = "",
    val redirectScheme: String = "rainbownative",
    val chains: List<Chain> = listOf(Chain.ETHEREUM)
)
