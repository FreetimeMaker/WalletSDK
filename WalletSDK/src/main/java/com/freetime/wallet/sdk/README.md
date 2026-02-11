# Crypto Wallet SDK

A complete cryptocurrency wallet SDK for Android that requires no API keys. All cryptographic operations are performed locally on the device.

## Features

- **BIP39 Mnemonic Generation** - Generate and validate mnemonic phrases
- **HD Wallet Support** - Hierarchical Deterministic wallets with BIP32
- **Multi-Currency** - Support for Bitcoin, Ethereum, and other cryptocurrencies
- **Address Generation** - Generate addresses using BIP44 derivation paths
- **Transaction Signing** - ECDSA-based transaction signing
- **Secure Storage** - Encrypted wallet file storage
- **No API Keys Required** - Fully offline operation

## Installation

Add the SDK to your Android project:

```gradle
dependencies {
    implementation("org.bouncycastle:bcprov-jdk15on:1.70")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0")
}
```

## Usage

### Creating a Wallet

```kotlin
val walletCore = CryptoWalletCore()

// Create a new wallet with auto-generated mnemonic
val wallet = walletCore.createWallet("MyWallet")
println("Mnemonic: ${wallet.mnemonic}")

// Or create with existing mnemonic
val existingMnemonic = "abandon ability able about above absent absorb abstract absurd abuse access accident account accuse achieve acid acoustic acquire across act action actor actress actual"
val wallet2 = walletCore.createWallet("MyWallet2", existingMnemonic)
```

### Deriving Addresses

```kotlin
// Bitcoin address (BIP44 path)
val bitcoinAddress = walletCore.deriveAddress("MyWallet", "m/44'/0'/0'/0/0")
println("Bitcoin: $bitcoinAddress")

// Ethereum address
val ethereumAddress = walletCore.deriveAddress("MyWallet", "m/44'/60'/0'/0/0")
println("Ethereum: $ethereumAddress")

// Testnet addresses
val testnetAddress = walletCore.deriveAddress("MyWallet", "m/44'/0'/0'/0/0", "testnet")
```

### Signing Transactions

```kotlin
val transactionData = "Example transaction data".toByteArray()
val signature = walletCore.signTransaction("MyWallet", "m/44'/0'/0'/0/0", transactionData)
println("Signature: ${signature.contentToString()}")

// Verify signature
val publicKey = Hex.decode(walletCore.getWalletInfo("MyWallet")["addresses"]?.values?.first()?.get("publicKey") as String)
val isValid = walletCore.verifySignature(publicKey, transactionData, signature)
println("Valid: $isValid")
```

### Wallet Management

```kotlin
// Get wallet information (without private keys)
val walletInfo = walletCore.getWalletInfo("MyWallet")
println("Wallet info: $walletInfo")

// Export private key (use with caution!)
val privateKey = walletCore.exportPrivateKey("MyWallet", "m/44'/0'/0'/0/0")

// Save wallet to file
walletCore.saveWallet("MyWallet", "mywallet.dat")

// Save with password encryption
walletCore.saveWallet("MyWallet", "mywallet_encrypted.dat", "myPassword")

// Load wallet from file
walletCore.loadWallet("LoadedWallet", "mywallet.dat")

// Load encrypted wallet
walletCore.loadWallet("LoadedWallet2", "mywallet_encrypted.dat", "myPassword")
```

## Security Features

- **Local Key Generation** - All keys are generated locally using secure random
- **BIP39/BIP32/BIP44 Compliance** - Industry standard deterministic wallet implementation
- **AES Encryption** - Wallet files can be encrypted with AES-256
- **No External Dependencies** - No API calls or external services required
- **Secure Memory Handling** - Proper handling of sensitive data

## Supported Cryptocurrencies

- Bitcoin (BTC) - `m/44'/0'/0'/0/0`
- Ethereum (ETH) - `m/44'/60'/0'/0/0`
- Litecoin (LTC) - `m/44'/2'/0'/0/0`
- Dogecoin (DOGE) - `m/44'/3'/0'/0/0`
- And any other BIP44-compatible cryptocurrency

## Network Support

- **Mainnet** - Production blockchain networks
- **Testnet** - Testing networks (Bitcoin Testnet, etc.)

## Requirements

- Android API 26+
- Kotlin 1.8+
- Java 17

## License

This SDK is provided as-is for educational and development purposes. Use at your own risk.

## Security Warning

This SDK handles private keys and sensitive cryptographic material. Always:
- Keep mnemonics and private keys secure
- Use encrypted storage for production apps
- Never expose private keys in logs or error messages
- Consider hardware security modules for high-value applications
