# Reglas ProGuard/R8 para Calma Zen Launcher
-keep class com.zen.calma.service.ZenAppBlockerService { *; }
-keep class com.zen.calma.service.ZenNotificationBlockerService { *; }
-keep class com.zen.calma.service.LockscreenQuoteReceiver { *; }
-keep class com.zen.calma.service.ZenCallScreeningService { *; }
-keep class com.zen.calma.shield.ZenShieldActivity { *; }
-keep class androidx.core.content.FileProvider { *; }
