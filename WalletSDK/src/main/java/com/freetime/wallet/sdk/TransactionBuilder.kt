package com.freetime.wallet.sdk

import org.bouncycastle.util.encoders.Hex
import java.math.BigInteger
import java.security.MessageDigest
import java.security.Signature

data class TransactionInput(
    val txid: String,
    val vout: Int,
    val amount: Long,
    val scriptPubKey: String,
    val privateKey: String
)

data class TransactionOutput(
    val address: String,
    val amount: Long
)

data class Transaction(
    val version: Int = 1,
    val inputs: List<TransactionInput>,
    val outputs: List<TransactionOutput>,
    val locktime: Int = 0
)

object TransactionBuilder {
    
    fun createBitcoinTransaction(
        inputs: List<TransactionInput>,
        outputs: List<TransactionOutput>,
        fee: Long = 1000,
        locktime: Int = 0
    ): ByteArray {
        // Calculate total input and output amounts
        val totalInput = inputs.sumOf { it.amount }
        val totalOutput = outputs.sumOf { it.amount }
        
        if (totalInput < totalOutput + fee) {
            throw IllegalArgumentException("Insufficient funds")
        }
        
        // Create transaction structure
        val tx = Transaction(1, inputs, outputs, locktime)
        return serializeBitcoinTransaction(tx)
    }
    
    fun createEthereumTransaction(
        from: String,
        to: String,
        value: BigInteger,
        nonce: Long,
        gasPrice: BigInteger,
        gasLimit: Long,
        data: ByteArray = ByteArray(0)
    ): ByteArray {
        // Ethereum transaction structure (simplified)
        val txData = mutableListOf<ByteArray>()
        
        // RLP encoding (simplified)
        txData.add(rlpEncode(nonce)) // nonce
        txData.add(rlpEncode(gasPrice)) // gasPrice
        txData.add(rlpEncode(gasLimit)) // gasLimit
        txData.add(rlpEncode(to)) // to
        txData.add(rlpEncode(value)) // value
        txData.add(rlpEncode(data)) // data
        
        // Chain ID (1 for Ethereum mainnet)
        txData.add(rlpEncode(1)) // chainId
        txData.add(ByteArray(0)) // empty r
        txData.add(ByteArray(0)) // empty s
        
        return rlpEncodeList(txData)
    }
    
    fun createCosmosTransaction(
        fromAddress: String,
        toAddress: String,
        amount: String,
        denom: String,
        fee: String,
        gasLimit: Long,
        memo: String = "",
        accountNumber: Long,
        sequence: Long,
        chainId: String
    ): ByteArray {
        // Cosmos transaction structure (simplified)
        val msgSend = mapOf(
            "@type" to "/cosmos.bank.v1beta1.MsgSend",
            "from_address" to fromAddress,
            "to_address" to toAddress,
            "amount" to listOf(mapOf("denom" to denom, "amount" to amount))
        )
        
        val feeObj = mapOf(
            "amount" to listOf(mapOf("denom" to denom, "amount" to fee)),
            "gas_limit" to gasLimit.toString()
        )
        
        val tx = mapOf(
            "msg" to listOf(msgSend),
            "fee" to feeObj,
            "memo" to memo,
            "signatures" to emptyList<Map<String, Any>>()
        )
        
        return serializeJson(tx)
    }
    
    fun signBitcoinTransaction(transaction: ByteArray, privateKey: String, inputIndex: Int): ByteArray {
        // Create hash for signing
        val hashToSign = createBitcoinSignatureHash(transaction, privateKey, inputIndex)
        
        // Sign with private key
        val privateKeyBytes = Hex.decode(privateKey)
        val signature = signWithPrivateKey(hashToSign, privateKeyBytes)
        
        // Add signature to transaction
        return addSignatureToBitcoinTransaction(transaction, signature, inputIndex)
    }
    
    fun signEthereumTransaction(transaction: ByteArray, privateKey: String, chainId: Int): ByteArray {
        val privateKeyBytes = Hex.decode(privateKey)
        
        // Create hash for signing
        val hashToSign = createEthereumSignatureHash(transaction, chainId)
        
        // Sign with private key
        val signature = signWithPrivateKey(hashToSign, privateKeyBytes)
        
        // Extract r, s, v from signature
        val r = signature.sliceArray(0..31)
        val s = signature.sliceArray(32..63)
        val v = (signature[64].toInt() + 27 + chainId * 2 + 35).toByte()
        
        // Rebuild transaction with signature
        return addSignatureToEthereumTransaction(transaction, r, s, v)
    }
    
    fun signCosmosTransaction(transaction: ByteArray, privateKey: String): ByteArray {
        val privateKeyBytes = Hex.decode(privateKey)
        
        // Create hash for signing
        val hashToSign = MessageDigest.getInstance("SHA-256").digest(transaction)
        
        // Sign with private key
        val signature = signWithPrivateKey(hashToSign, privateKeyBytes)
        
        // Add signature to transaction
        return addSignatureToCosmosTransaction(transaction, signature)
    }
    
    private fun serializeBitcoinTransaction(tx: Transaction): ByteArray {
        val result = mutableListOf<Byte>()
        
        // Version (4 bytes, little endian)
        result.addAll(tx.version.toLittleEndianBytes())
        
        // Input count
        result.add(tx.inputs.size.toByte())
        
        // Inputs
        for (input in tx.inputs) {
            // TXID (32 bytes, reversed)
            result.addAll(Hex.decode(input.txid).reversed())
            
            // Vout (4 bytes, little endian)
            result.addAll(input.vout.toLittleEndianBytes())
            
            // Script length (placeholder, will be added during signing)
            result.add(0x00)
            
            // Sequence (4 bytes)
            result.addAll(0xffffffff.toLittleEndianBytes())
        }
        
        // Output count
        result.add(tx.outputs.size.toByte())
        
        // Outputs
        for (output in tx.outputs) {
            // Amount (8 bytes, little endian)
            result.addAll(output.amount.toLittleEndianBytes())
            
            // Script length and script (simplified)
            val script = createOutputScript(output.address)
            result.add(script.size.toByte())
            result.addAll(script.toList())
        }
        
        // Locktime (4 bytes)
        result.addAll(tx.locktime.toLittleEndianBytes())
        
        return result.toByteArray()
    }
    
    private fun createOutputScript(address: String): ByteArray {
        // Simplified P2PKH script
        return byteArrayOf(
            0x76, // OP_DUP
            0xa9, // OP_HASH160
            0x14, // 20 bytes
            *ByteArray(20), // Address hash (placeholder)
            0x88, // OP_EQUALVERIFY
            0xac  // OP_CHECKSIG
        )
    }
    
    private fun createBitcoinSignatureHash(transaction: ByteArray, privateKey: String, inputIndex: Int): ByteArray {
        // Simplified signature hash creation
        val hash = MessageDigest.getInstance("SHA-256").digest(transaction)
        return MessageDigest.getInstance("SHA-256").digest(hash)
    }
    
    private fun createEthereumSignatureHash(transaction: ByteArray, chainId: Int): ByteArray {
        val keccak = org.bouncycastle.crypto.digests.KeccakDigest(256)
        keccak.update(transaction, 0, transaction.size)
        val hash = ByteArray(32)
        keccak.doFinal(hash, 0)
        return hash
    }
    
    private fun signWithPrivateKey(hash: ByteArray, privateKey: ByteArray): ByteArray {
        val signature = Signature.getInstance("SHA256withECDSA")
        val keyFactory = java.security.KeyFactory.getInstance("EC")
        val spec = java.security.spec.ECPrivateKeySpec(BigInteger(1, privateKey), 
            org.bouncycastle.jce.ECNamedCurveTable.getParameterSpec("secp256k1"))
        val privateKeyObj = keyFactory.generatePrivate(spec)
        
        signature.initSign(privateKeyObj)
        signature.update(hash)
        return signature.sign()
    }
    
    private fun addSignatureToBitcoinTransaction(transaction: ByteArray, signature: ByteArray, inputIndex: Int): ByteArray {
        // Simplified - in reality, this would parse and modify the transaction structure
        return transaction + signature
    }
    
    private fun addSignatureToEthereumTransaction(transaction: ByteArray, r: ByteArray, s: ByteArray, v: Byte): ByteArray {
        // Simplified - in reality, this would parse and modify the RLP structure
        return transaction + r + s + byteArrayOf(v)
    }
    
    private fun addSignatureToCosmosTransaction(transaction: ByteArray, signature: ByteArray): ByteArray {
        // Simplified - in reality, this would parse and modify the JSON structure
        return transaction + signature
    }
    
    private fun rlpEncode(value: Any): ByteArray {
        return when (value) {
            is Long -> rlpEncodeBigInteger(BigInteger.valueOf(value))
            is BigInteger -> rlpEncodeBigInteger(value)
            is String -> rlpEncodeString(value)
            is ByteArray -> rlpEncodeBytes(value)
            else -> ByteArray(0)
        }
    }
    
    private fun rlpEncodeBigInteger(value: BigInteger): ByteArray {
        val bytes = value.toByteArray()
        return if (bytes[0].toInt() < 0) bytes.sliceArray(1..bytes.lastIndex) else bytes
    }
    
    private fun rlpEncodeString(value: String): ByteArray {
        return value.toByteArray()
    }
    
    private fun rlpEncodeBytes(value: ByteArray): ByteArray {
        return if (value.size == 1 && value[0].toInt() < 0x80) {
            value
        } else {
            byteArrayOf((value.size + 0x80).toByte()) + value
        }
    }
    
    private fun rlpEncodeList(items: List<ByteArray>): ByteArray {
        val concatenated = items.flatMap { it.toList() }.toByteArray()
        val length = concatenated.size
        return if (length < 56) {
            byteArrayOf((length + 0xc0).toByte()) + concatenated
        } else {
            val lengthBytes = length.toLittleEndianBytes()
            byteArrayOf((lengthBytes.size + 0xf7).toByte()) + lengthBytes + concatenated
        }
    }
    
    private fun serializeJson(data: Any): ByteArray {
        // Simplified JSON serialization
        return data.toString().toByteArray()
    }
    
    private fun Int.toLittleEndianBytes(): ByteArray {
        return byteArrayOf(
            this.toByte(),
            (this shr 8).toByte(),
            (this shr 16).toByte(),
            (this shr 24).toByte()
        )
    }
    
    private fun Long.toLittleEndianBytes(): ByteArray {
        return byteArrayOf(
            this.toByte(),
            (this shr 8).toByte(),
            (this shr 16).toByte(),
            (this shr 24).toByte(),
            (this shr 32).toByte(),
            (this shr 40).toByte(),
            (this shr 48).toByte(),
            (this shr 56).toByte()
        )
    }
}
