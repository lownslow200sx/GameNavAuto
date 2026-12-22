# Keep MapLibre, Car App Library, and Kotlin Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.gamenav.auto.**$$serializer { *; }
-keepclassmembers class com.gamenav.auto.** {
    *** Companion;
}
-keepclasseswithmembers class com.gamenav.auto.** {
    kotlinx.serialization.KSerializer serializer(...);
}
