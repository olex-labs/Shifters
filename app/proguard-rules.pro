# Backup JSON (kotlinx.serialization): tieni i serializer generati delle classi del backup.
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class com.turni.app.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.turni.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
