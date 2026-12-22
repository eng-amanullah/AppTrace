# Keep AppTrace domain models safe under R8/ProGuard when serializing.
-keepattributes *Annotation*
-keep class com.apptrace.domain.model.** { *; }
