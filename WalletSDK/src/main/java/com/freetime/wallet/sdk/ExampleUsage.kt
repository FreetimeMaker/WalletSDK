package com.freetime.wallet.sdk

import java.math.BigInteger

fun main() {
    val walletManager = WalletManager()
    
    // Create a multi-chain wallet
    val wallet = walletManager.createMultiChainWallet("MyMultiChainWallet")
    println("Multi-chain wallet created with mnemonic: ${wallet.getMnemonic()}")
    
    // Get addresses for different blockchains
    println("\n=== Bitcoin-based addresses ===")
    val bitcoinAddresses = wallet.getBitcoinAddresses()
    bitcoinAddresses.forEach { (symbol, address) ->
        println("$symbol: $address")
    }
    
    println("\n=== Ethereum-based addresses ===")
    val ethereumAddresses = wallet.getEthereumAddresses()
    ethereumAddresses.forEach { (symbol, address) ->
        println("$symbol: $address")
    }
    
    println("\n=== Cosmos-based addresses ===")
    val cosmosAddresses = wallet.getCosmosAddresses()
    cosmosAddresses.forEach { (symbol, address) ->
        println("$symbol: $address")
    }
    
    // Get specific addresses
    println("\n=== Specific addresses ===")
    val btcAddress = wallet.getAddress("BTC")
    val ethAddress = wallet.getAddress("ETH")
    val atomAddress = wallet.getAddress("ATOM")
    
    println("Bitcoin: $btcAddress")
    println("Ethereum: $ethAddress")
    println("Cosmos: $atomAddress")
    
    // Validate addresses
    println("\n=== Address validation ===")
    println("BTC address valid: ${wallet.validateAddress(btcAddress, "BTC")}")
    println("ETH address valid: ${wallet.validateAddress(ethAddress, "ETH")}")
    println("ATOM address valid: ${wallet.validateAddress(atomAddress, "ATOM")}")
    
    // Create transactions
    println("\n=== Transaction creation ===")
    
    // Bitcoin transaction example
    try {
        val bitcoinTx = wallet.createBitcoinTransaction(
            inputs = listOf(
                TransactionInput(
                    txid = "a3f1c9e8b7d6a5f4e3d2c1b0a9f8e7d6c5b4a3f2e1d0c9b8a7f6e5d4c3b2a1f",
                    vout = 0,
                    amount = 100000, // 0.001 BTC in satoshis
                    scriptPubKey = "76a9141234567890abcdef1234567890abcdef1234567888ac",
                    privateKey = wallet.getPrivateKey("BTC")
                )
            ),
            outputs = listOf(
                TransactionOutput(
                    address = "1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa",
                    amount = 90000 // 0.0009 BTC
                )
            ),
            fee = 10000 // 0.0001 BTC fee
        )
        println("Bitcoin transaction created: ${bitcoinTx.contentToString()}")
    } catch (e: Exception) {
        println("Bitcoin transaction error: ${e.message}")
    }
    
    // Ethereum transaction example
    try {
        val ethereumTx = wallet.createEthereumTransaction(
            to = "0x742d35Cc6634C0532925a3b8D4C9db96C4b4Db45",
            value = BigInteger("1000000000000000000"), // 1 ETH in wei
            nonce = 0,
            gasPrice = BigInteger("20000000000"), // 20 gwei
            gasLimit = 21000
        )
        println("Ethereum transaction created: ${ethereumTx.contentToString()}")
    } catch (e: Exception) {
        println("Ethereum transaction error: ${e.message}")
    }
    
    // Cosmos transaction example
    try {
        val cosmosTx = wallet.createCosmosTransaction(
            toAddress = "cosmos1example...",
            amount = "1000000",
            denom = "uatom",
            fee = "5000",
            gasLimit = 200000,
            memo = "Test transaction"
        )
        println("Cosmos transaction created: ${cosmosTx.contentToString()}")
    } catch (e: Exception) {
        println("Cosmos transaction error: ${e.message}")
    }
    
    // Get wallet information
    println("\n=== Wallet information ===")
    val walletInfo = wallet.getWalletInfo()
    println("Wallet info: $walletInfo")
    
    // Save wallet
    wallet.saveWallet("multichain_wallet.dat")
    println("Multi-chain wallet saved")
    
    // Load wallet
    val loadedWallet = walletManager.loadMultiChainWallet("LoadedWallet", "multichain_wallet.dat")
    println("Multi-chain wallet loaded")
    println("Loaded wallet mnemonic: ${loadedWallet.getMnemonic()}")
    
    // Export private keys (be careful!)
    println("\n=== Private key export (use with caution!) ===")
    val btcPrivateKey = wallet.exportPrivateKey("BTC")
    val ethPrivateKey = wallet.exportPrivateKey("ETH")
    
    println("BTC private key: $btcPrivateKey")
    println("ETH private key: $ethPrivateKey")
    
    // Show supported blockchains
    println("\n=== Supported blockchains ===")
    val supportedChains = wallet.getSupportedBlockchains()
    supportedChains.forEach { blockchain ->
        println("${blockchain.name} (${blockchain.symbol}): ${blockchain.addressType}")
    }
}
