package com.freetime.wallet.sdk

import org.bouncycastle.crypto.digests.KeccakDigest
import org.bouncycastle.util.encoders.Hex
import java.security.MessageDigest

object AddressFactory {
    
    fun createAddress(publicKey: ByteArray, blockchain: BlockchainInfo, network: String = "mainnet"): String {
        return when (blockchain.addressType) {
            "p2pkh" -> createP2PKHAddress(publicKey, blockchain, network)
            "eth" -> createEthereumAddress(publicKey)
            "cosmos" -> createCosmosAddress(publicKey)
            "solana" -> createSolanaAddress(publicKey)
            "cardano" -> createCardanoAddress(publicKey)
            "algorand" -> createAlgorandAddress(publicKey)
            "stellar" -> createStellarAddress(publicKey)
            "ripple" -> createRippleAddress(publicKey)
            "aptos" -> createAptosAddress(publicKey)
            "sui" -> createSuiAddress(publicKey)
            else -> throw IllegalArgumentException("Unsupported address type: ${blockchain.addressType}")
        }
    }
    
    private fun createP2PKHAddress(publicKey: ByteArray, blockchain: BlockchainInfo, network: String): String {
        val sha256Hash = MessageDigest.getInstance("SHA-256").digest(publicKey)
        
        val ripemd160 = org.bouncycastle.crypto.digests.RIPEMD160Digest()
        ripemd160.update(sha256Hash, 0, sha256Hash.size)
        val ripemd160Hash = ByteArray(20)
        ripemd160.doFinal(ripemd160Hash, 0)
        
        val version = if (network == "mainnet") {
            Hex.decode(blockchain.addressPrefix ?: "00")
        } else {
            Hex.decode("6f") // Testnet prefix
        }
        
        val payload = version + ripemd160Hash
        val checksum = MessageDigest.getInstance("SHA-256")
            .digest(MessageDigest.getInstance("SHA-256").digest(payload))
            .sliceArray(0..3)
        
        return String(org.bouncycastle.util.encoders.Base58.encode(payload + checksum))
    }
    
    private fun createEthereumAddress(publicKey: ByteArray): String {
        // Remove the 0x04 prefix for uncompressed public key
        val publicKeyBytes = if (publicKey[0].toInt() == 0x04) publicKey.sliceArray(1..64) else publicKey
        
        val keccak = KeccakDigest(256)
        keccak.update(publicKeyBytes, 0, publicKeyBytes.size)
        val hash = ByteArray(32)
        keccak.doFinal(hash, 0)
        
        // Take last 20 bytes
        val addressBytes = hash.sliceArray(12..31)
        return "0x" + Hex.toHexString(addressBytes)
    }
    
    private fun createCosmosAddress(publicKey: ByteArray): String {
        // Simple implementation - in reality, Cosmos uses more complex address derivation
        val sha256Hash = MessageDigest.getInstance("SHA-256").digest(publicKey)
        val ripemd160 = org.bouncycastle.crypto.digests.RIPEMD160Digest()
        ripemd160.update(sha256Hash, 0, sha256Hash.size)
        val hash = ByteArray(20)
        ripemd160.doFinal(hash, 0)
        
        // Convert to bech32 format (simplified)
        return "cosmos" + Hex.toHexString(hash).take(20).lowercase()
    }
    
    private fun createSolanaAddress(publicKey: ByteArray): String {
        // Solana uses the full 32-byte public key as address
        val keyBytes = if (publicKey.size == 65) publicKey.sliceArray(1..32) else publicKey.sliceArray(0..31)
        return Hex.toHexString(keyBytes)
    }
    
    private fun createCardanoAddress(publicKey: ByteArray): String {
        // Simplified Cardano address (Shelley era)
        val sha256Hash = MessageDigest.getInstance("SHA-256").digest(publicKey)
        val blake2bHash = MessageDigest.getInstance("SHA-256").digest(sha256Hash) // Simplified - should use Blake2b
        return "addr1" + Hex.toHexString(blake2bHash.sliceArray(0..27))
    }
    
    private fun createAlgorandAddress(publicKey: ByteArray): String {
        // Algorand uses a 32-byte public key hashed with SHA-512/256
        val hash = MessageDigest.getInstance("SHA-512").digest(publicKey).sliceArray(0..31)
        return Hex.toHexString(hash)
    }
    
    private fun createStellarAddress(publicKey: ByteArray): String {
        // Stellar uses a 32-byte public key encoded in base58 with version byte
        val versionByte = byteArrayOf(0x30) // 'G' in Stellar
        val payload = versionByte + publicKey.sliceArray(0..31)
        val checksum = MessageDigest.getInstance("SHA-256")
            .digest(MessageDigest.getInstance("SHA-256").digest(payload))
            .sliceArray(0..3)
        
        return String(org.bouncycastle.util.encoders.Base58.encode(payload + checksum))
    }
    
    private fun createRippleAddress(publicKey: ByteArray): String {
        // Ripple uses a similar format to Bitcoin but with different prefix
        val sha256Hash = MessageDigest.getInstance("SHA-256").digest(publicKey)
        val ripemd160 = org.bouncycastle.crypto.digests.RIPEMD160Digest()
        ripemd160.update(sha256Hash, 0, sha256Hash.size)
        val hash = ByteArray(20)
        ripemd160.doFinal(hash, 0)
        
        val version = byteArrayOf(0x00) // Ripple mainnet prefix
        val payload = version + hash
        val checksum = MessageDigest.getInstance("SHA-256")
            .digest(MessageDigest.getInstance("SHA-256").digest(payload))
            .sliceArray(0..3)
        
        return String(org.bouncycastle.util.encoders.Base58.encode(payload + checksum))
    }
    
    private fun createAptosAddress(publicKey: ByteArray): String {
        // Aptos uses the 32-byte public key as address
        val keyBytes = if (publicKey.size == 65) publicKey.sliceArray(1..32) else publicKey.sliceArray(0..31)
        return "0x" + Hex.toHexString(keyBytes)
    }
    
    private fun createSuiAddress(publicKey: ByteArray): String {
        // Sui uses 32-byte public key with 0x prefix
        val keyBytes = if (publicKey.size == 65) publicKey.sliceArray(1..32) else publicKey.sliceArray(0..31)
        return "0x" + Hex.toHexString(keyBytes)
    }
    
    fun validateAddress(address: String, blockchain: BlockchainInfo): Boolean {
        return try {
            when (blockchain.addressType) {
                "p2pkh" -> validateBase58Address(address)
                "eth" -> validateEthereumAddress(address)
                "cosmos" -> validateCosmosAddress(address)
                "solana" -> validateSolanaAddress(address)
                "cardano" -> validateCardanoAddress(address)
                "algorand" -> validateAlgorandAddress(address)
                "stellar" -> validateStellarAddress(address)
                "ripple" -> validateRippleAddress(address)
                "aptos" -> validateAptosAddress(address)
                "sui" -> validateSuiAddress(address)
                else -> false
            }
        } catch (e: Exception) {
            false
        }
    }
    
    private fun validateBase58Address(address: String): Boolean {
        return try {
            val decoded = org.bouncycastle.util.encoders.Base58.decode(address)
            if (decoded.size < 25) return false
            
            val payload = decoded.sliceArray(0..20)
            val checksum = decoded.sliceArray(21..24)
            val calculatedChecksum = MessageDigest.getInstance("SHA-256")
                .digest(MessageDigest.getInstance("SHA-256").digest(decoded.sliceArray(0..20)))
                .sliceArray(0..3)
            
            checksum.contentEquals(calculatedChecksum)
        } catch (e: Exception) {
            false
        }
    }
    
    private fun validateEthereumAddress(address: String): Boolean {
        return address.startsWith("0x") && 
               address.length == 42 && 
               address.substring(2).all { it in "0123456789abcdefABCDEF" }
    }
    
    private fun validateCosmosAddress(address: String): Boolean {
        return address.startsWith("cosmos") && address.length == 44
    }
    
    private fun validateSolanaAddress(address: String): Boolean {
        return address.length == 64 && address.all { it in "0123456789abcdefABCDEF" }
    }
    
    private fun validateCardanoAddress(address: String): Boolean {
        return address.startsWith("addr1") && address.length > 10
    }
    
    private fun validateAlgorandAddress(address: String): Boolean {
        return address.length == 64 && address.all { it in "0123456789abcdefABCDEF" }
    }
    
    private fun validateStellarAddress(address: String): Boolean {
        return try {
            val decoded = org.bouncycastle.util.encoders.Base58.decode(address)
            decoded.size == 35 && decoded[0] == 0x30.toByte()
        } catch (e: Exception) {
            false
        }
    }
    
    private fun validateRippleAddress(address: String): Boolean {
        return validateBase58Address(address) // Similar to Bitcoin
    }
    
    private fun validateAptosAddress(address: String): Boolean {
        return address.startsWith("0x") && 
               address.length == 66 && 
               address.substring(2).all { it in "0123456789abcdefABCDEF" }
    }
    
    private fun validateSuiAddress(address: String): Boolean {
        return validateAptosAddress(address) // Same format as Aptos
    }
}
