# kotlinx.serialization keeps its generated serializers.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class **$$serializer { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
# SQLCipher JNI
-keep class net.zetetic.database.** { *; }
-keep class org.maplibre.** { *; }
-keep class org.bouncycastle.crypto.signers.Ed25519Signer { *; }
-keep class org.bouncycastle.crypto.params.Ed25519PublicKeyParameters { *; }
-dontwarn org.bouncycastle.**
