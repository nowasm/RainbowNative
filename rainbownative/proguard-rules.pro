# RainbowNative ProGuard Rules

# Keep public API
-keep class com.aspect.rainbownative.RainbowNative { *; }
-keep class com.aspect.rainbownative.RainbowConfig { *; }
-keep class com.aspect.rainbownative.RainbowCallback { *; }
-keep class com.aspect.rainbownative.model.** { *; }
-keep class com.aspect.rainbownative.wallet.WalletInfo { *; }
-keep class com.aspect.rainbownative.bridge.** { *; }

# Keep Reown / WalletConnect
-keep class com.reown.** { *; }
-keep class com.walletconnect.** { *; }

# Keep JNA (used by Reown/uniffi)
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
