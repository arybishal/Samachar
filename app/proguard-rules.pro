# Samachar v1.2.0 R8 keep rules: WorkManager instantiates workers by class
# name from its database, so they must not be renamed/removed.
-keep class com.arybishal.samachar.work.** { *; }
-keep class com.arybishal.samachar.radio.RadioService { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-dontwarn org.json.**
# v1.3.0 widgets: AppWidgetProvider classes are instantiated by the system
# from the manifest, so they must not be renamed/removed.
-keep class com.arybishal.samachar.widget.** { *; }

# v1.6.0 sherpa-onnx: JNI looks up config fields/methods by name, so the
# whole API package must keep its names under R8.
-keep class com.k2fsa.sherpa.onnx.** { *; }
-dontwarn com.k2fsa.sherpa.onnx.**
# v1.6.1 voice pack extraction (same keep rules as TechKura's working voice)
-keep class org.apache.commons.compress.archivers.tar.** { *; }
-keep class org.apache.commons.compress.compressors.bzip2.** { *; }
-dontwarn org.apache.commons.compress.**
-keep class org.apache.commons.io.** { *; }
-keep class org.apache.commons.lang3.** { *; }
-dontwarn org.apache.commons.io.**
-dontwarn org.apache.commons.lang3.**
