# Shift Preceptor Android Release R8 / ProGuard Rules
-keepattributes *Annotation*, InnerClasses, Signature

-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-keepclassmembers class **$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep class com.traos.shiftpreceptor.MainActivity { *; }
