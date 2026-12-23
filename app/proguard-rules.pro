# JobPilot AI - ProGuard Rules

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp { *; }
-keep class * extends dagger.hilt.android.HiltApplication { *; }

# Keep Room entities and DAOs
-keep class com.jobpilot.ai.data.local.entity.** { *; }
-keep class com.jobpilot.ai.data.local.dao.** { *; }
-keep class com.jobpilot.ai.data.local.JobPilotDatabase { *; }

# Keep Hilt ViewModels
-keep class com.jobpilot.ai.presentation.**.*ViewModel { *; }
-keep class com.jobpilot.ai.di.** { *; }

# Keep Serialization
-keep class kotlinx.serialization.** { *; }
-keep @kotlinx.serialization.Serializable class * { *; }

# Keep WebView JavaScript Interface
-keepclassmembers class com.jobpilot.ai.service.AgentWebViewManager$JsInterface {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep Retrofit models
-keep class com.jobpilot.ai.data.remote.model.** { *; }

# Keep Domain models
-keep class com.jobpilot.ai.domain.model.** { *; }

# Keep Application class
-keep class com.jobpilot.ai.JobPilotApplication { *; }

# Keep Services
-keep class com.jobpilot.ai.service.** { *; }

# OkHttp
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**

# Retrofit
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }
-dontwarn retrofit2.**

# Gson
-keep class com.google.gson.** { *; }

# Coil
-keep class coil3.** { *; }

# Material3
-keep class androidx.compose.material3.** { *; }

# Navigation
-keep class androidx.navigation.** { *; }

# WorkManager
-keep class androidx.work.** { *; }

# Room
-keep class androidx.room.** { *; }

# Hilt
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp { *; }

# Coroutines
-keep class kotlinx.coroutines.** { *; }

# Suppress warnings
-dontwarn org.jetbrains.annotations.**
-dontwarn kotlin.**
-dontwarn javax.annotation.**
-dontwarn sun.misc.Unsafe