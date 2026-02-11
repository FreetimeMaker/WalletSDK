package com.freetime.wallet.sdk

class WalletManager {
    private val walletCore = CryptoWalletCore()
    
    fun createMultiChainWallet(name: String, mnemonic: String? = null): MultiChainWallet {
        val walletData = walletCore.createWallet(name, mnemonic)
        return MultiChainWallet(walletData, walletCore)
    }
    
    fun loadMultiChainWallet(name: String, filename: String, password: String? = null): MultiChainWallet {
        walletCore.loadWallet(name, filename, password)
        val walletData = walletCore.getWalletInfo(name)
        return MultiChainWallet(walletData, walletCore)
    }
}

class MultiChainWallet(
    private val walletData: Map<String, Any>,
    private val walletCore: CryptoWalletCore
) {
    private val name = walletData["name"] as String
    private val mnemonic = walletData["mnemonic"] as String
    
    fun getMnemonic(): String = mnemonic
    
    fun getAddress(blockchainId: Int, account: Int = 0, addressIndex: Int = 0): String {
        val blockchain = BlockchainRegistry.getBlockchain(blockchainId)
            ?: throw IllegalArgumentException("Unsupported blockchain: $blockchainId")
        
        val path = BlockchainRegistry.getDerivationPath(blockchainId, account, 0, addressIndex)
        return walletCore.deriveAddress(name, path)
    }
    
    fun getAddress(symbol: String, account: Int = 0, addressIndex: Int = 0): String {
        val blockchain = BlockchainRegistry.getBlockchain(symbol)
            ?: throw IllegalArgumentException("Unsupported blockchain: $symbol")
        
        return getAddress(blockchain.id, account, addressIndex)
    }
    
    fun getAllAddresses(account: Int = 0, addressIndex: Int = 0): Map<String, String> {
        val addresses = mutableMapOf<String, String>()
        
        for (blockchain in BlockchainRegistry.getAllBlockchains()) {
            try {
                val address = getAddress(blockchain.id, account, addressIndex)
                addresses[blockchain.symbol] = address
            } catch (e: Exception) {
                // Skip unsupported blockchains
            }
        }
        
        return addresses
    }
    
    fun getBitcoinAddresses(account: Int = 0, addressIndex: Int = 0): Map<String, String> {
        val addresses = mutableMapOf<String, String>()
        
        for (blockchain in BlockchainRegistry.getBitcoinBasedChains()) {
            try {
                val address = getAddress(blockchain.id, account, addressIndex)
                addresses[blockchain.symbol] = address
            } catch (e: Exception) {
                // Skip unsupported blockchains
            }
        }
        
        return addresses
    }
    
    fun getEthereumAddresses(account: Int = 0, addressIndex: Int = 0): Map<String, String> {
        val addresses = mutableMapOf<String, String>()
        
        for (blockchain in BlockchainRegistry.getEthereumBasedChains()) {
            try {
                val address = getAddress(blockchain.id, account, addressIndex)
                addresses[blockchain.symbol] = address
            } catch (e: Exception) {
                // Skip unsupported blockchains
            }
        }
        
        return addresses
    }
    
    fun getCosmosAddresses(account: Int = 0, addressIndex: Int = 0): Map<String, String> {
        val addresses = mutableMapOf<String, String>()
        
        for (blockchain in BlockchainRegistry.getCosmosBasedChains()) {
            try {
                val address = getAddress(blockchain.id, account, addressIndex)
                addresses[blockchain.symbol] = address
            } catch (e: Exception) {
                // Skip unsupported blockchains
            }
        }
        
        return addresses
    }
    
    fun getPrivateKey(blockchainId: Int, account: Int = 0, addressIndex: Int = 0): String {
        val path = BlockchainRegistry.getDerivationPath(blockchainId, account, 0, addressIndex)
        return walletCore.exportPrivateKey(name, path)
    }
    
    fun getPrivateKey(symbol: String, account: Int = 0, addressIndex: Int = 0): String {
        val blockchain = BlockchainRegistry.getBlockchain(symbol)
            ?: throw IllegalArgumentException("Unsupported blockchain: $symbol")
        
        return getPrivateKey(blockchain.id, account, addressIndex)
    }
    
    fun signTransaction(blockchainId: Int, transactionData: ByteArray, account: Int = 0, addressIndex: Int = 0): ByteArray {
        val path = BlockchainRegistry.getDerivationPath(blockchainId, account, 0, addressIndex)
        return walletCore.signTransaction(name, path, transactionData)
    }
    
    fun signTransaction(symbol: String, transactionData: ByteArray, account: Int = 0, addressIndex: Int = 0): ByteArray {
        val blockchain = BlockchainRegistry.getBlockchain(symbol)
            ?: throw IllegalArgumentException("Unsupported blockchain: $symbol")
        
        return signTransaction(blockchain.id, transactionData, account, addressIndex)
    }
    
    fun createBitcoinTransaction(
        inputs: List<TransactionInput>,
        outputs: List<TransactionOutput>,
        fee: Long = 1000,
        account: Int = 0
    ): ByteArray {
        val unsignedTx = TransactionBuilder.createBitcoinTransaction(inputs, outputs, fee)
        
        // Sign each input
        var signedTx = unsignedTx
        for ((index, input) in inputs.withIndex()) {
            val privateKey = getPrivateKey(0, account) // Bitcoin has coinType 0
            signedTx = TransactionBuilder.signBitcoinTransaction(signedTx, privateKey, index)
        }
        
        return signedTx
    }
    
    fun createEthereumTransaction(
        to: String,
        value: BigInteger,
        nonce: Long,
        gasPrice: BigInteger,
        gasLimit: Long,
        data: ByteArray = ByteArray(0),
        account: Int = 0
    ): ByteArray {
        val from = getAddress(60, account) // Ethereum has coinType 60
        val unsignedTx = TransactionBuilder.createEthereumTransaction(from, to, value, nonce, gasPrice, gasLimit, data)
        
        val privateKey = getPrivateKey(60, account)
        return TransactionBuilder.signEthereumTransaction(unsignedTx, privateKey, 1) // Chain ID 1 for mainnet
    }
    
    fun createCosmosTransaction(
        toAddress: String,
        amount: String,
        denom: String,
        fee: String,
        gasLimit: Long,
        memo: String = "",
        account: Int = 0,
        chainId: String = "cosmoshub-4"
    ): ByteArray {
        val fromAddress = getAddress(118, account) // Cosmos has coinType 118
        val unsignedTx = TransactionBuilder.createCosmosTransaction(
            fromAddress, toAddress, amount, denom, fee, gasLimit, memo, 0, 0, chainId
        )
        
        val privateKey = getPrivateKey(118, account)
        return TransactionBuilder.signCosmosTransaction(unsignedTx, privateKey)
    }
    
    fun validateAddress(address: String, blockchainId: Int): Boolean {
        val blockchain = BlockchainRegistry.getBlockchain(blockchainId)
            ?: return false
        
        return AddressFactory.validateAddress(address, blockchain)
    }
    
    fun validateAddress(address: String, symbol: String): Boolean {
        val blockchain = BlockchainRegistry.getBlockchain(symbol)
            ?: return false
        
        return AddressFactory.validateAddress(address, blockchain)
    }
    
    fun getSupportedBlockchains(): List<BlockchainInfo> {
        return BlockchainRegistry.getAllBlockchains()
    }
    
    fun getWalletInfo(): Map<String, Any> {
        return walletCore.getWalletInfo(name)
    }
    
    fun saveWallet(filename: String, password: String? = null) {
        walletCore.saveWallet(name, filename, password)
    }
    
    fun exportPrivateKey(blockchainId: Int, account: Int = 0, addressIndex: Int = 0): String {
        return getPrivateKey(blockchainId, account, addressIndex)
    }
    
    fun exportPrivateKey(symbol: String, account: Int = 0, addressIndex: Int = 0): String {
        return getPrivateKey(symbol, account, addressIndex)
    }
}
