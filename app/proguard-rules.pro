# kotlinx.serialization keeps its generated serializers via annotations.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.hex.gitareader.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.hex.gitareader.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
