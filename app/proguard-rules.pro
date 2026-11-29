# Kasiel-Player — regras de R8.
# Compose e Media3 já trazem as regras necessárias nos próprios AARs.
# Mantemos apenas o necessário para reflexão usada pela Media3 Session e para o
# Preview de notificação.

-keepattributes *Annotation*, InnerClasses, Signature, SourceFile, LineNumberTable
-keep class androidx.media3.session.** { *; }
-keep class com.kasiel.player.playback.PlaybackService { *; }

# Não precisa de nomes amigáveis para stack traces de terceiros no release.
-renamesourcefileattribute SourceFile
