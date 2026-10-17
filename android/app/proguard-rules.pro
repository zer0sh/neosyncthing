# Reglas de ProGuard para Ktor y Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keepclassmembers enum * { *; }

# Mantener clases de datos y modelos
-keep class net.syncthing.android.data.models.** { *; }
