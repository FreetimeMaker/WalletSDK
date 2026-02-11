package com.freetime.wallet.sdk

import java.security.*
import java.security.spec.*
import javax.crypto.*
import javax.crypto.spec.*
import org.bouncycastle.jce.ECNamedCurveTable
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.digests.RIPEMD160Digest
import org.bouncycastle.crypto.macs.HMac
import org.bouncycastle.crypto.params.KeyParameter
import org.bouncycastle.util.encoders.Base58
import org.bouncycastle.util.encoders.Hex
import java.io.File
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import kotlin.random.Random

data class WalletData(
    val name: String,
    val mnemonic: String,
    val seed: String,
    val masterPrivateKey: String,
    val masterChainCode: String,
    val addresses: MutableMap<String, AddressData> = mutableMapOf()
)

data class AddressData(
    val address: String,
    val privateKey: String,
    val publicKey: String,
    val path: String
)

class CryptoWalletCore {
    private val wallets = mutableMapOf<String, WalletData>()
    private val mnemonicWords = listOf(
        "abandon", "ability", "able", "about", "above", "absent", "absorb", "abstract",
        "absurd", "abuse", "access", "accident", "account", "accuse", "achieve", "acid",
        "acoustic", "acquire", "across", "act", "action", "actor", "actress", "actual",
        "acute", "ad", "adapt", "add", "addict", "address", "adjust", "admit",
        "adult", "advance", "advice", "aerobic", "affair", "afford", "afraid", "again",
        "age", "agent", "agree", "ahead", "aim", "air", "airport", "aisle",
        "alarm", "album", "alcohol", "alert", "alien", "all", "alley", "allow",
        "almost", "alone", "alpha", "already", "also", "alter", "always", "amateur",
        "amazing", "among", "amount", "amused", "analyst", "anchor", "ancient", "anger",
        "angle", "angry", "animal", "ankle", "announce", "annual", "another", "answer",
        "antenna", "antique", "anxiety", "any", "apart", "apology", "appear", "apple",
        "approve", "april", "arch", "arctic", "area", "arena", "argue", "arm",
        "armed", "armor", "army", "around", "arrange", "arrest", "arrive", "arrow",
        "art", "artefact", "artist", "artwork", "ask", "aspect", "assault", "asset",
        "assist", "assume", "asthma", "athlete", "atom", "attack", "attend", "attitude",
        "attract", "auction", "audit", "august", "aunt", "author", "auto", "autumn",
        "average", "avocado", "avoid", "awake", "aware", "away", "awesome", "awful",
        "awkward", "axis"
    )

    init {
        Security.addProvider(BouncyCastleProvider())
    }

    fun generateMnemonic(entropyBytes: ByteArray? = null): String {
        val entropy = entropyBytes ?: ByteArray(16) { Random.nextInt(256).toByte() }
        
        val sha256Hash = MessageDigest.getInstance("SHA-256").digest(entropy)
        val checksumBits = sha256Hash.joinToString("") { 
            String.format("%8s", Integer.toBinaryString(it.toInt() and 0xFF)).replace(' ', '0')
        }.take(entropy.size * 8 / 32)
        
        val entropyBits = entropy.joinToString("") { 
            String.format("%8s", Integer.toBinaryString(it.toInt() and 0xFF)).replace(' ', '0')
        }
        val fullBits = entropyBits + checksumBits
        
        val mnemonic = mutableListOf<String>()
        for (i in fullBits.indices step 11) {
            val index = fullBits.substring(i, minOf(i + 11, fullBits.length)).toInt(2)
            mnemonic.add(mnemonicWords[index % mnemonicWords.size])
        }
        
        return mnemonic.joinToString(" ")
    }

    fun mnemonicToSeed(mnemonic: String, passphrase: String = ""): ByteArray {
        val mnemonicBytes = mnemonic.toByteArray(Charsets.UTF_8)
        val salt = ("mnemonic$passphrase").toByteArray(Charsets.UTF_8)
        
        val spec = PBEKeySpec(mnemonic.toString().toCharArray(), salt, 2048, 512)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512")
        return factory.generateSecret(spec).encoded
    }

    fun seedToMasterKey(seed: ByteArray): Pair<ByteArray, ByteArray> {
        val hmac = HMac(SHA256Digest())
        hmac.init(KeyParameter("Bitcoin seed".toByteArray()))
        hmac.update(seed, 0, seed.size)
        val output = ByteArray(64)
        hmac.doFinal(output, 0)
        
        val masterPrivateKey = output.sliceArray(0..31)
        val masterChainCode = output.sliceArray(32..63)
        
        return Pair(masterPrivateKey, masterChainCode)
    }

    fun deriveChildKey(
        parentKey: ByteArray, 
        parentChainCode: ByteArray, 
        index: Int
    ): Pair<ByteArray, ByteArray> {
        val indexBytes = ByteArray(4)
        indexBytes[0] = (index shr 24).toByte()
        indexBytes[1] = (index shr 16).toByte()
        indexBytes[2] = (index shr 8).toByte()
        indexBytes[3] = index.toByte()
        
        val data = if (index >= 0x80000000) {
            ByteArray(1 + parentKey.size + 4) { 0 } + parentKey + indexBytes
        } else {
            val publicKey = privateToPublic(parentKey)
            publicKey + indexBytes
        }
        
        val hmac = HMac(SHA256Digest())
        hmac.init(KeyParameter(parentChainCode))
        hmac.update(data, 0, data.size)
        val output = ByteArray(64)
        hmac.doFinal(output, 0)
        
        val childPrivateKey = output.sliceArray(0..31)
        val childChainCode = output.sliceArray(32..63)
        
        val childPrivateKeyInt = BigInteger(1, childPrivateKey)
        val parentKeyInt = BigInteger(1, parentKey)
        
        val curveParams = ECNamedCurveTable.getParameterSpec("secp256k1")
        val order = curveParams.n
        
        val childKey = (childPrivateKeyInt + parentKeyInt) % order
        return Pair(childKey.toByteArray(), childChainCode)
    }

    fun privateToPublic(privateKey: ByteArray): ByteArray {
        val curveParams = ECNamedCurveTable.getParameterSpec("secp256k1")
        val keyFactory = KeyFactory.getInstance("EC")
        val privateSpec = ECPrivateKeySpec(BigInteger(1, privateKey), curveParams)
        val privateKeyObj = keyFactory.generatePrivate(privateSpec)
        
        val keyPairGenerator = KeyPairGenerator.getInstance("EC")
        keyPairGenerator.initialize(curveParams)
        
        val ecPrivateKey = privateKeyObj as ECPrivateKey
        val publicParams = ECParameterSpec(
            curveParams.curve,
            curveParams.g,
            curveParams.n,
            curveParams.h
        )
        val publicPoint = curveParams.g.multiply(ecPrivateKey.s)
        val publicSpec = ECPublicKeySpec(publicPoint, publicParams)
        val publicKeyObj = keyFactory.generatePublic(publicSpec) as ECPublicKey
        
        val x = publicKeyObj.w.affineX.toByteArray()
        val y = publicKeyObj.w.affineY.toByteArray()
        
        return byteArrayOf(0x04) + x + y
    }

    fun publicToAddress(publicKey: ByteArray, network: String = "mainnet"): String {
        val sha256Hash = MessageDigest.getInstance("SHA-256").digest(publicKey)
        
        val ripemd160 = RIPEMD160Digest()
        ripemd160.update(sha256Hash, 0, sha256Hash.size)
        val ripemd160Hash = ByteArray(20)
        ripemd160.doFinal(ripemd160Hash, 0)
        
        val version = if (network == "mainnet") byteArrayOf(0x00) else byteArrayOf(0x6f)
        val payload = version + ripemd160Hash
        
        val checksum = MessageDigest.getInstance("SHA-256")
            .digest(MessageDigest.getInstance("SHA-256").digest(payload))
            .sliceArray(0..3)
        
        return String(Base58.encode(payload + checksum))
    }

    fun createWallet(name: String, mnemonic: String? = null): WalletData {
        val walletMnemonic = mnemonic ?: generateMnemonic()
        val seed = mnemonicToSeed(walletMnemonic)
        val (masterPrivateKey, masterChainCode) = seedToMasterKey(seed)
        
        val wallet = WalletData(
            name = name,
            mnemonic = walletMnemonic,
            seed = Hex.toHexString(seed),
            masterPrivateKey = Hex.toHexString(masterPrivateKey),
            masterChainCode = Hex.toHexString(masterChainCode)
        )
        
        wallets[name] = wallet
        return wallet
    }

    fun deriveAddress(
        walletName: String, 
        path: String = "m/44'/0'/0'/0/0", 
        network: String = "mainnet"
    ): String {
        val wallet = wallets[walletName] ?: throw IllegalArgumentException("Wallet $walletName not found")
        
        var privateKey = Hex.decode(wallet.masterPrivateKey)
        var chainCode = Hex.decode(wallet.masterChainCode)
        
        val pathParts = path.split("/").drop(1)
        for (part in pathParts) {
            if (part == "m") continue
            
            val hardened = part.endsWith("'")
            var index = part.dropLast(if (hardened) 1 else 0).toInt()
            
            if (hardened) {
                index += 0x80000000
            }
            
            val (childKey, childChainCode) = deriveChildKey(privateKey, chainCode, index)
            privateKey = childKey
            chainCode = childChainCode
        }
        
        val publicKey = privateToPublic(privateKey)
        val address = publicToAddress(publicKey, network)
        
        wallet.addresses[path] = AddressData(
            address = address,
            privateKey = Hex.toHexString(privateKey),
            publicKey = Hex.toHexString(publicKey),
            path = path
        )
        
        return address
    }

    fun signTransaction(walletName: String, path: String, transactionData: ByteArray): ByteArray {
        val wallet = wallets[walletName] ?: throw IllegalArgumentException("Wallet $walletName not found")
        val addressData = wallet.addresses[path] ?: throw IllegalArgumentException("Address path $path not found")
        
        val privateKey = Hex.decode(addressData.privateKey)
        
        val curveParams = ECNamedCurveTable.getParameterSpec("secp256k1")
        val keyFactory = KeyFactory.getInstance("EC")
        val privateSpec = ECPrivateKeySpec(BigInteger(1, privateKey), curveParams)
        val privateKeyObj = keyFactory.generatePrivate(privateSpec) as ECPrivateKey
        
        val signature = Signature.getInstance("SHA256withECDSA")
        signature.initSign(privateKeyObj)
        signature.update(transactionData)
        return signature.sign()
    }

    fun verifySignature(publicKey: ByteArray, message: ByteArray, signature: ByteArray): Boolean {
        return try {
            val curveParams = ECNamedCurveTable.getParameterSpec("secp256k1")
            val keyFactory = KeyFactory.getInstance("EC")
            
            val x = publicKey.sliceArray(1..32)
            val y = publicKey.sliceArray(33..64)
            val publicPoint = curveParams.curve.createPoint(BigInteger(1, x), BigInteger(1, y))
            val publicSpec = ECPublicKeySpec(publicPoint, curveParams)
            val publicKeyObj = keyFactory.generatePublic(publicSpec)
            
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKeyObj)
            verifier.update(message)
            verifier.verify(signature)
        } catch (e: Exception) {
            false
        }
    }

    fun getWalletInfo(walletName: String): Map<String, Any> {
        val wallet = wallets[walletName] ?: throw IllegalArgumentException("Wallet $walletName not found")
        
        return mapOf(
            "name" to wallet.name,
            "mnemonic" to wallet.mnemonic,
            "addresses" to wallet.addresses.mapValues { (_, addressData) ->
                mapOf(
                    "address" to addressData.address,
                    "publicKey" to addressData.publicKey,
                    "path" to addressData.path
                )
            }
        )
    }

    fun exportPrivateKey(walletName: String, path: String): String {
        val wallet = wallets[walletName] ?: throw IllegalArgumentException("Wallet $walletName not found")
        val addressData = wallet.addresses[path] ?: throw IllegalArgumentException("Address path $path not found")
        return addressData.privateKey
    }

    fun saveWallet(walletName: String, filename: String, password: String? = null) {
        val wallet = wallets[walletName] ?: throw IllegalArgumentException("Wallet $walletName not found")
        
        val walletJson = kotlinx.serialization.json.Json.encodeToString(
            kotlinx.serialization.serializer<WalletData>(),
            wallet
        ).toByteArray()
        
        if (password != null) {
            val secretKey = SecretKeySpec(
                MessageDigest.getInstance("SHA-256").digest(password.toByteArray()),
                "AES"
            )
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(walletJson)
            
            File(filename).writeBytes(iv + encrypted)
        } else {
            File(filename).writeBytes(walletJson)
        }
    }

    fun loadWallet(walletName: String, filename: String, password: String? = null) {
        val fileData = File(filename).readBytes()
        
        val walletData = if (password != null) {
            val secretKey = SecretKeySpec(
                MessageDigest.getInstance("SHA-256").digest(password.toByteArray()),
                "AES"
            )
            val iv = fileData.sliceArray(0..15)
            val encrypted = fileData.sliceArray(16 until fileData.size)
            
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, IvParameterSpec(iv))
            cipher.doFinal(encrypted)
        } else {
            fileData
        }
        
        val wallet = kotlinx.serialization.json.Json.decodeFromString<WalletData>(
            String(walletData, Charsets.UTF_8)
        )
        
        wallets[walletName] = wallet
    }
}
