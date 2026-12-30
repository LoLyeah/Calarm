# Keep serialization models for JSON/XML template import & export, DataStore, Room & Direct Boot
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
-keep,includedescriptorclasses class dev.calarm.app.domain.model.**$$serializer { *; }
-keepclassmembers class dev.calarm.app.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class dev.calarm.app.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.calarm.app.domain.update.**$$serializer { *; }
-keepclassmembers class dev.calarm.app.domain.update.** {
    *** Companion;
}
-keepclasseswithmembers class dev.calarm.app.domain.update.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.calarm.app.service.**$$serializer { *; }
-keepclassmembers class dev.calarm.app.service.** {
    *** Companion;
}
-keepclasseswithmembers class dev.calarm.app.service.** {
    kotlinx.serialization.KSerializer serializer(...);
}
