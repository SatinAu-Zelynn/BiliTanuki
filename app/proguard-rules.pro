-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class cn.satinau.biliclient.wear.model.**$$serializer { *; }
-keepclassmembers class cn.satinau.biliclient.wear.model.** {
    *** Companion;
}
