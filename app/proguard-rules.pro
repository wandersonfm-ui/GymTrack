-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.gymtrack.app.**$$serializer { *; }
-keepclassmembers class com.gymtrack.app.** { *** Companion; }
-keepclasseswithmembers class com.gymtrack.app.** { kotlinx.serialization.KSerializer serializer(...); }

# Credential Manager (login com Google)
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
