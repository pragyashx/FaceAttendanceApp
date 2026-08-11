# Add project specific ProGuard rules here.

# Runtime annotations and generic signatures are used by Firebase serialization.
-keepattributes Signature,*Annotation*

# Keep Firebase classes
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# Keep TensorFlow Lite classes
-keep class org.tensorflow.lite.** { *; }

# Keep ML Kit classes
-keep class com.google.mlkit.** { *; }

# Keep Room generated implementations and WorkManager worker entry points.
-keep class androidx.room.** { *; }
-keep class androidx.work.** { *; }

# Keep application entry points referenced from the manifest and model inference.
-keep class com.college.faceattendance.application.** { *; }
-keep class com.college.faceattendance.services.** { *; }
-keep class com.college.faceattendance.utils.FaceNetModel { *; }
-keep class com.college.faceattendance.utils.OfflineAttendanceSyncWorker { *; }

# Keep data model classes
-keep class com.college.faceattendance.models.** { *; }
-keepclassmembers class com.college.faceattendance.models.** { <fields>; }

# Keep Parcelable classes
-keepclassmembers class * implements android.os.Parcelable {
    static ** CREATOR;
}

# Keep Serializable classes
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Keep ViewBinding classes
-keep class **.databinding.** { *; }

# Keep Kotlin Metadata
-keep class kotlin.Metadata { *; }

# Remove logging in release builds
-assumenosideeffects class timber.log.Timber {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
}

# Optional logging and GPU delegate classes are not present on every runtime.
-dontwarn org.slf4j.impl.StaticLoggerBinder
-dontwarn org.tensorflow.lite.gpu.GpuDelegateFactory$Options$GpuBackend
-dontwarn org.tensorflow.lite.gpu.GpuDelegateFactory$Options
