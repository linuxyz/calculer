# Calculer release keep rules.

-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*
-renamesourcefileattribute SourceFile

# JNI entry points and PARI engine types constructed from native code.
-keep class local.paricalc.pari.PariEngine { *; }
-keep class local.paricalc.pari.PariEngine$Companion { *; }
-keep class local.paricalc.pari.EvalResult { *; }
-keep class local.paricalc.pari.** { *; }
-keep class local.paricalc.engine.** { *; }

-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

-keepclassmembers class local.paricalc.pari.PariEngine {
    native <methods>;
}

# Theme / settings / example models used by JSON and persistence.
-keep class local.paricalc.theme.** { *; }
-keep class local.paricalc.settings.** { *; }
-keep class local.paricalc.examples.** { *; }
-keep class local.paricalc.docs.** { *; }
-keep class local.paricalc.json.** { *; }
-keep class local.paricalc.i18n.** { *; }

# FileProvider and launcher activity.
-keep class androidx.core.content.FileProvider { *; }
-keep class local.paricalc.MainActivity { *; }

# Kotlin metadata used by coroutines and Compose.
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-dontwarn kotlinx.**
