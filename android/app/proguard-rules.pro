# Add project specific ProGuard rules here.
# Keep Retrofit models
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.cartlogai.android.data.model.** { *; }
