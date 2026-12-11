-keep class com.kqm.jss.data.remote.dto.** { *; }
-keep class com.kqm.jss.data.local.** { *; }
-keepclassmembers class * {
    @retrofit2.http.* <methods>;
}
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
