# RainbowNative

A lightweight wallet connection SDK for native Android games and apps. Similar to [RainbowKit](https://rainbowkit.com) but designed for native integration with game engines like **Unity** and **Cocos Creator**.

## Features

- **Bottom Sheet Wallet Selector** - Beautiful wallet selection UI, similar to RainbowKit
- **3 Wallets Supported** - OKX, Trust Wallet, Coinbase Wallet
- **Game Engine Bridges** - Built-in support for Unity and Cocos Creator
- **WalletConnect v2** - Uses standard WalletConnect Sign protocol via Reown SDK
- **Lightweight** - No Compose dependency, standard Android Views for UI
- **Open Source & Free** - Apache 2.0 license

## Quick Start

### Prerequisites

1. Get a free **Project ID** from [cloud.reown.com](https://cloud.reown.com)
2. Android SDK 23+ (Android 6.0)
3. Java 11+

### Installation

Add the AAR to your project, or include via Gradle:

```kotlin
// settings.gradle.kts
dependencyResolution {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

// app/build.gradle.kts
dependencies {
    implementation(project(":rainbownative"))
    // or: implementation("com.aspect:rainbownative:1.0.0")
}
```

### Basic Usage (Native Android)

```kotlin
// 1. Initialize (once in your Activity/Application)
RainbowNative.init(activity, RainbowConfig(
    projectId = "YOUR_REOWN_PROJECT_ID",
    appName = "My Game",
    appDescription = "A blockchain game",
    appUrl = "https://mygame.com",
    chains = listOf(Chain.ETHEREUM, Chain.BSC, Chain.POLYGON)
))

// 2. Connect wallet (shows bottom sheet selector)
RainbowNative.showWalletSelector(object : RainbowCallback<Account> {
    override fun onSuccess(result: Account) {
        Log.d("Wallet", "Connected: ${result.address} on chain ${result.chainId}")
    }
    override fun onError(error: String) {
        Log.e("Wallet", "Error: $error")
    }
})

// 3. Sign a message
RainbowNative.signMessage("Hello Web3", object : RainbowCallback<String> {
    override fun onSuccess(result: String) {
        Log.d("Wallet", "Signature: $result")
    }
    override fun onError(error: String) { /* handle error */ }
})

// 4. Send a transaction
RainbowNative.sendTransaction(
    to = "0xRecipientAddress",
    value = "0x0",
    data = "0x",
    callback = object : RainbowCallback<String> {
        override fun onSuccess(result: String) {
            Log.d("Wallet", "Tx hash: $result")
        }
        override fun onError(error: String) { /* handle error */ }
    }
)

// 5. Disconnect
RainbowNative.disconnect()

// 6. Get current account
val account = RainbowNative.getAccount()
```

### Event Listeners

```kotlin
RainbowNative.onAccountChanged = { account ->
    // Account or chain changed
}

RainbowNative.onDisconnected = {
    // Wallet disconnected
}

RainbowNative.onError = { error ->
    // Error occurred
}
```

## Unity Integration

### Setup

1. Build the `rainbownative` module to get the AAR file:
   ```
   ./gradlew :rainbownative:assembleRelease
   ```
2. Copy `rainbownative/build/outputs/aar/rainbownative-release.aar` to `Assets/Plugins/Android/`
3. Also copy the Reown SDK dependencies (android-core, sign) AARs

### Unity C# Usage

```csharp
using UnityEngine;

public class RainbowNativeReceiver : MonoBehaviour
{
    private AndroidJavaClass bridge;

    void Start()
    {
        bridge = new AndroidJavaClass("com.aspect.rainbownative.bridge.UnityBridge");

        // Initialize
        string initJson = JsonUtility.ToJson(new {
            requestId = "init_1",
            method = "init",
            @params = new {
                projectId = "YOUR_PROJECT_ID",
                appName = "My Unity Game"
            }
        });
        bridge.CallStatic("handleRequest", initJson);
    }

    // Connect wallet
    public void ConnectWallet()
    {
        string json = "{\"requestId\":\"c1\",\"method\":\"connect\",\"params\":{}}";
        bridge.CallStatic("handleRequest", json);
    }

    // Connect to specific wallet
    public void ConnectOKX()
    {
        string json = "{\"requestId\":\"c2\",\"method\":\"connect\",\"params\":{\"walletId\":\"okx\"}}";
        bridge.CallStatic("handleRequest", json);
    }

    // Sign message
    public void SignMessage()
    {
        string json = "{\"requestId\":\"s1\",\"method\":\"signMessage\",\"params\":{\"message\":\"Hello Web3\"}}";
        bridge.CallStatic("handleRequest", json);
    }

    // Callbacks from SDK (called via UnitySendMessage)
    void OnWalletResponse(string json)
    {
        Debug.Log("Wallet response: " + json);
        // Parse JSON: {"requestId":"c1","method":"connect","result":{"address":"0x...","chainId":1}}
    }

    void OnWalletEvent(string json)
    {
        Debug.Log("Wallet event: " + json);
        // Parse JSON: {"event":"disconnected","data":{}}
    }
}
```

### AndroidManifest.xml additions for Unity

```xml
<!-- Add to your AndroidManifest.xml -->
<queries>
    <package android:name="com.okinc.okex.gp" />
    <package android:name="com.wallet.crypto.trustapp" />
    <package android:name="org.toshi" />
</queries>
```

## Cocos Creator Integration

### Setup

1. Build the AAR and place it in `native/engine/android/` or add as a Gradle dependency
2. Register the bridge service in `build-templates/android/proj/app/src/main/assets/service.json`:
   ```json
   {"serviceClasses":["com.aspect.rainbownative.bridge.CocosBridge"]}
   ```

### TypeScript Usage

```typescript
import { sys, native } from 'cc';

class RainbowNativeConnector {
    private requestId = 0;
    private pendingCallbacks: Map<string, { resolve: Function, reject: Function }> = new Map();

    constructor() {
        if (sys.isNative && sys.os === sys.OS.ANDROID) {
            native.bridge.onNative = (channel: string, json: string) => {
                if (channel === 'rainbow') {
                    this.handleResponse(json);
                }
            };
        }
    }

    // Initialize SDK
    async init(projectId: string, appName: string): Promise<void> {
        return this.sendRequest('init', { projectId, appName });
    }

    // Connect wallet (shows bottom sheet)
    async connect(walletId?: string): Promise<{ address: string, chainId: number }> {
        return this.sendRequest('connect', walletId ? { walletId } : {});
    }

    // Sign message
    async signMessage(message: string): Promise<{ signature: string }> {
        return this.sendRequest('signMessage', { message });
    }

    // Send transaction
    async sendTransaction(to: string, value: string, data: string): Promise<{ txHash: string }> {
        return this.sendRequest('sendTransaction', { to, value, data });
    }

    // Disconnect
    async disconnect(): Promise<void> {
        return this.sendRequest('disconnect', {});
    }

    private sendRequest(method: string, params: any): Promise<any> {
        return new Promise((resolve, reject) => {
            const id = `req_${++this.requestId}`;
            this.pendingCallbacks.set(id, { resolve, reject });

            const json = JSON.stringify({ requestId: id, method, params });
            native.bridge.sendToNative('rainbow', json);
        });
    }

    private handleResponse(json: string) {
        const data = JSON.parse(json);

        if (data.event) {
            // Handle events
            console.log(`RainbowNative event: ${data.event}`, data.data);
            return;
        }

        const callback = this.pendingCallbacks.get(data.requestId);
        if (callback) {
            this.pendingCallbacks.delete(data.requestId);
            if (data.error) {
                callback.reject(new Error(data.error));
            } else {
                callback.resolve(data.result);
            }
        }
    }
}
```

## Supported Wallets

| Wallet | Package Name | Deep Link Scheme | Status |
|--------|-------------|-----------------|--------|
| OKX Wallet | `com.okinc.okex.gp` | `okx://` | Supported |
| Trust Wallet | `com.wallet.crypto.trustapp` | `trust://` | Supported |
| Coinbase Wallet | `org.toshi` | `cbwallet://` | Supported |

## Supported Chains

| Chain | Chain ID | Symbol |
|-------|---------|--------|
| Ethereum | 1 | ETH |
| BNB Smart Chain | 56 | BNB |
| Polygon | 137 | MATIC |
| Arbitrum One | 42161 | ETH |
| Optimism | 10 | ETH |
| Base | 8453 | ETH |
| Avalanche | 43114 | AVAX |

Custom chains can be added via `Chain(chainId, name, rpcUrl, symbol)`.

## JSON Bridge Protocol

All game engine communication uses a unified JSON protocol:

### Request (Game -> SDK)
```json
{"requestId": "r1", "method": "connect", "params": {}}
{"requestId": "r2", "method": "connect", "params": {"walletId": "okx"}}
{"requestId": "r3", "method": "signMessage", "params": {"message": "Hello"}}
{"requestId": "r4", "method": "sendTransaction", "params": {"to": "0x...", "value": "0x0", "data": "0x"}}
{"requestId": "r5", "method": "disconnect", "params": {}}
{"requestId": "r6", "method": "getState", "params": {}}
```

### Response (SDK -> Game)
```json
{"requestId": "r1", "method": "connect", "result": {"address": "0x...", "chainId": 1, "walletId": "okx"}}
{"requestId": "r3", "method": "signMessage", "result": {"signature": "0x..."}}
{"requestId": "r4", "method": "sendTransaction", "result": {"txHash": "0x..."}}
```

### Error (SDK -> Game)
```json
{"requestId": "r1", "method": "connect", "error": "User rejected"}
```

### Events (SDK -> Game, no requestId)
```json
{"event": "accountChanged", "data": {"address": "0x...", "chainId": 56}}
{"event": "disconnected", "data": {}}
{"event": "error", "data": {"error": "Connection lost"}}
```

## Project Structure

```
RainbowNative/
├── rainbownative/          # Android Library (AAR output)
│   ├── core/               # WC session management, deep links, storage
│   ├── wallet/             # Wallet configs, registry, detection
│   ├── model/              # Account, Chain, Result data classes
│   ├── ui/                 # BottomSheet, adapter, dialogs
│   └── bridge/             # Unity & Cocos Creator bridges
├── sample/                 # Demo Android app
└── README.md
```

## Building

```bash
# Build the AAR
./gradlew :rainbownative:assembleRelease

# Build the sample app
./gradlew :sample:assembleDebug

# Output locations:
# rainbownative/build/outputs/aar/rainbownative-release.aar
# sample/build/outputs/apk/debug/sample-debug.apk
```

## Requirements

- Android SDK 23+ (Android 6.0 Marshmallow)
- Java 11
- Kotlin 1.9+
- Reown Project ID (free at [cloud.reown.com](https://cloud.reown.com))

## License

Apache License 2.0 - Free for commercial and open source use.
