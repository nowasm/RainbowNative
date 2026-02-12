package com.aspect.rainbownative.model

/**
 * Represents a connected wallet account.
 *
 * @param address The Ethereum address (0x...)
 * @param chainId The chain ID (e.g. 1 for Ethereum Mainnet)
 * @param walletId Identifier of the connected wallet (e.g. "okx", "trust", "coinbase")
 */
data class Account(
    val address: String,
    val chainId: Long,
    val walletId: String
) {
    /** Short address display: 0x1234...abcd */
    val shortAddress: String
        get() {
            if (address.length <= 10) return address
            return "${address.take(6)}...${address.takeLast(4)}"
        }

    fun toJson(): String {
        return """{"address":"$address","chainId":$chainId,"walletId":"$walletId"}"""
    }
}
