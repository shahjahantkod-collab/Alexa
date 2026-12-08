# Keep stack trace line numbers & source filenames for Play Console crash symbolication
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve @Keep annotations and Firestore POJO domain models
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * {
    <fields>;
    <methods>;
}
-keep class com.example.domain.model.** { *; }

# Keep Firebase, App Check, Google Sign-In, and Credential Manager classes safely
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
