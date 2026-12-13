# keep the serialized model classes intact for kotlinx.serialization
-keep class com.instinct.ringx.data.** { *; }
-keepclassmembers class com.instinct.ringx.data.** { *; }
-keepattributes *Annotation*, InnerClasses, Signature
-dontwarn kotlinx.serialization.**
