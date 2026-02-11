package com.freetime.wallet.sdk

data class BlockchainInfo(
    val id: Int,
    val name: String,
    val symbol: String,
    val coinType: Int,
    val curve: String = "secp256k1",
    val addressPrefix: String? = null,
    val addressType: String = "p2pkh",
    val network: String = "mainnet"
)

object BlockchainRegistry {
    private val blockchains = mapOf(
        // Bitcoin-based chains
        0 to BlockchainInfo(0, "Bitcoin", "BTC", 0, addressPrefix = "00"),
        2 to BlockchainInfo(2, "Litecoin", "LTC", 2, addressPrefix = "30"),
        3 to BlockchainInfo(3, "Dogecoin", "DOGE", 3, addressPrefix = "1e"),
        5 to BlockchainInfo(5, "Dash", "DASH", 5, addressPrefix = "4c"),
        14 to BlockchainInfo(14, "Viacoin", "VIA", 14, addressPrefix = "47"),
        17 to BlockchainInfo(17, "Groestlcoin", "GRS", 17, addressPrefix = "22"),
        20 to BlockchainInfo(20, "DigiByte", "DGB", 20, addressPrefix = "1e"),
        22 to BlockchainInfo(22, "Monacoin", "MONA", 22, addressPrefix = "32"),
        42 to BlockchainInfo(42, "Decred", "DCR", 42, addressPrefix = "07"),
        57 to BlockchainInfo(57, "Syscoin", "SYS", 57, addressPrefix = "3f"),
        77 to BlockchainInfo(77, "Verge", "XVG", 77, addressPrefix = "1e"),
        119 to BlockchainInfo(119, "PIVX", "PIVX", 119, addressPrefix = "1e"),
        121 to BlockchainInfo(121, "Zen", "ZEN", 121, addressPrefix = "2089"),
        133 to BlockchainInfo(133, "Zcash", "ZEC", 133, addressPrefix = "1cb8"),
        136 to BlockchainInfo(136, "Firo", "FIRO", 136, addressPrefix = "8081"),
        137 to BlockchainInfo(137, "Rootstock", "RBTC", 137, addressPrefix = "00"),
        
        // Ethereum-based chains
        60 to BlockchainInfo(60, "Ethereum", "ETH", 60, addressType = "eth"),
        61 to BlockchainInfo(61, "Ethereum Classic", "ETC", 61, addressType = "eth"),
        56 to BlockchainInfo(56, "Binance Smart Chain", "BNB", 56, addressType = "eth"),
        128 to BlockchainInfo(128, "Huobi ECO Chain", "HT", 128, addressType = "eth"),
        137 to BlockchainInfo(137, "Polygon", "MATIC", 137, addressType = "eth"),
        250 to BlockchainInfo(250, "Fantom", "FTM", 250, addressType = "eth"),
        43114 to BlockchainInfo(43114, "Avalanche", "AVAX", 43114, addressType = "eth"),
        42161 to BlockchainInfo(42161, "Arbitrum", "ARB", 42161, addressType = "eth"),
        10 to BlockchainInfo(10, "Optimism", "OP", 10, addressType = "eth"),
        
        // Cosmos-based chains
        118 to BlockchainInfo(118, "Cosmos Hub", "ATOM", 118, addressType = "cosmos"),
        714 to BlockchainInfo(714, "Binance Chain", "BNB", 714, addressType = "cosmos"),
        431 to BlockchainInfo(431, "Osmosis", "OSMO", 431, addressType = "cosmos"),
        880 to BlockchainInfo(880, "Secret Network", "SCRT", 880, addressType = "cosmos"),
        
        // Other chains
        74 to BlockchainInfo(74, "ICON", "ICX", 74, addressType = "icon"),
        501 to BlockchainInfo(501, "Solana", "SOL", 501, addressType = "solana"),
        397 to BlockchainInfo(397, "Near", "NEAR", 397, addressType = "near"),
        306 to BlockchainInfo(306, "Polkadot", "DOT", 306, addressType = "polkadot"),
        354 to BlockchainInfo(354, "Kusama", "KSM", 354, addressType = "polkadot"),
        224 to BlockchainInfo(224, "Cardano", "ADA", 224, addressType = "cardano"),
        1815 to BlockchainInfo(1815, "Algorand", "ALGO", 1815, addressType = "algorand"),
        463 to BlockchainInfo(463, "Hedera", "HBAR", 463, addressType = "hedera"),
        566 to BlockchainInfo(566, "Flow", "FLOW", 566, addressType = "flow"),
        394 to BlockchainInfo(394, "Tezos", "XTZ", 394, addressType = "tezos"),
        249 to BlockchainInfo(249, "Stellar", "XLM", 249, addressType = "stellar"),
        2 to BlockchainInfo(2, "Ripple", "XRP", 144, addressType = "ripple"),
        714 to BlockchainInfo(714, "Aptos", "APT", 714, addressType = "aptos"),
        433 to BlockchainInfo(433, "Sui", "SUI", 433, addressType = "sui")
    )
    
    fun getBlockchain(id: Int): BlockchainInfo? {
        return blockchains[id]
    }
    
    fun getBlockchain(symbol: String): BlockchainInfo? {
        return blockchains.values.find { it.symbol.equals(symbol, ignoreCase = true) }
    }
    
    fun getAllBlockchains(): List<BlockchainInfo> {
        return blockchains.values.sortedBy { it.name }
    }
    
    fun getBitcoinBasedChains(): List<BlockchainInfo> {
        return blockchains.values.filter { it.addressType == "p2pkh" }.sortedBy { it.name }
    }
    
    fun getEthereumBasedChains(): List<BlockchainInfo> {
        return blockchains.values.filter { it.addressType == "eth" }.sortedBy { it.name }
    }
    
    fun getCosmosBasedChains(): List<BlockchainInfo> {
        return blockchains.values.filter { it.addressType == "cosmos" }.sortedBy { it.name }
    }
    
    fun getDerivationPath(blockchainId: Int, account: Int = 0, change: Int = 0, address: Int = 0): String {
        val blockchain = getBlockchain(blockchainId) ?: throw IllegalArgumentException("Unknown blockchain: $blockchainId")
        return "m/44'/${blockchain.coinType}'/$account'/$change/$address"
    }
    
    fun getDerivationPath(symbol: String, account: Int = 0, change: Int = 0, address: Int = 0): String {
        val blockchain = getBlockchain(symbol) ?: throw IllegalArgumentException("Unknown blockchain: $symbol")
        return getDerivationPath(blockchain.id, account, change, address)
    }
}
