-keep class com.kqm.jss.data.remote.dto.** { *; }
-keepclassmembers class * {
    @retrofit2.http.* <methods>;
}
-keepattributes Signature,InnerClasses,EnclosingMethod
-dontwarn okhttp3.**
-dontwarn retrofit2.**
