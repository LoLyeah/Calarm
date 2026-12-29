# Keep serialization models for JSON/XML template import & export
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.calarm.app.domain.transfer.**$$serializer { *; }
-keepclassmembers class dev.calarm.app.domain.transfer.** {
    *** Companion;
}
-keepclasseswithmembers class dev.calarm.app.domain.transfer.** {
    kotlinx.serialization.KSerializer serializer(...);
}
