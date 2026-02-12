package com.aspect.rainbownative.model

/**
 * Represents an EVM-compatible blockchain.
 *
 * @param chainId Numeric chain ID
 * @param name Human-readable chain name
 * @param rpcUrl Default RPC endpoint URL
 * @param symbol Native currency symbol
 * @param blockExplorerUrl Block explorer URL (optional)
 */
data class Chain(
    val chainId: Long,
    val name: String,
    val rpcUrl: String = "",
    val symbol: String = "ETH",
    val blockExplorerUrl: String = ""
) {
    /** WalletConnect-style chain reference: "eip155:1" */
    val caip2: String get() = "eip155:$chainId"

    companion object {
        val ETHEREUM = Chain(
            chainId = 1,
            name = "Ethereum",
            rpcUrl = "https://eth.drpc.org",
            symbol = "ETH",
            blockExplorerUrl = "https://etherscan.io"
        )
        val BSC = Chain(
            chainId = 56,
            name = "BNB Smart Chain",
            rpcUrl = "https://bsc-dataseed.binance.org",
            symbol = "BNB",
            blockExplorerUrl = "https://bscscan.com"
        )
        val POLYGON = Chain(
            chainId = 137,
            name = "Polygon",
            rpcUrl = "https://polygon.drpc.org",
            symbol = "MATIC",
            blockExplorerUrl = "https://polygonscan.com"
        )
        val ARBITRUM = Chain(
            chainId = 42161,
            name = "Arbitrum One",
            rpcUrl = "https://arb1.arbitrum.io/rpc",
            symbol = "ETH",
            blockExplorerUrl = "https://arbiscan.io"
        )
        val OPTIMISM = Chain(
            chainId = 10,
            name = "Optimism",
            rpcUrl = "https://mainnet.optimism.io",
            symbol = "ETH",
            blockExplorerUrl = "https://optimistic.etherscan.io"
        )
        val BASE = Chain(
            chainId = 8453,
            name = "Base",
            rpcUrl = "https://mainnet.base.org",
            symbol = "ETH",
            blockExplorerUrl = "https://basescan.org"
        )
        val AVALANCHE = Chain(
            chainId = 43114,
            name = "Avalanche",
            rpcUrl = "https://api.avax.network/ext/bc/C/rpc",
            symbol = "AVAX",
            blockExplorerUrl = "https://snowtrace.io"
        )

        /** All predefined chains */
        val ALL = listOf(ETHEREUM, BSC, POLYGON, ARBITRUM, OPTIMISM, BASE, AVALANCHE)
    }
}
