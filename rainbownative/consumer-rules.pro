# Consumer ProGuard rules for RainbowNative
# These rules are automatically applied to consuming apps

-keep class com.aspect.rainbownative.RainbowNative { *; }
-keep class com.aspect.rainbownative.RainbowConfig { *; }
-keep class com.aspect.rainbownative.RainbowCallback { *; }
-keep class com.aspect.rainbownative.model.** { *; }
-keep class com.aspect.rainbownative.wallet.WalletInfo { *; }
-keep class com.aspect.rainbownative.bridge.** { *; }

-keep class com.reown.** { *; }
-keep class com.walletconnect.** { *; }
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
