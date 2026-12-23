package com.jobpilot.ai.di

import com.google.inject.name.Names
import com.jobpilot.ai.data.remote.api.JobSearchApiService
import com.jobpilot.ai.data.remote.api.NimApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val NIM_BASE_URL = "https://integrate.api.nvidia.com/v1/"
    private const val JOB_SEARCH_BASE_URL = "https://api.jobpilot.ai/v1/" // Placeholder - replace with actual backend
    private const val NIM_API_KEY = "YOUR_NVIDIA_NIM_API_KEY" // Replace with actual key

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            val requestBuilder = original.newBuilder()
                .header("Authorization", "Bearer $NIM_API_KEY")
                .header("Accept", "application/json")
                .method(original.method, original.body)
            val request = requestBuilder.build()
            chain.proceed(request)
        }

        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .addInterceptor(authInterceptor)
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.TimeUnit.SECONDS)
            .writeTimeout(60, java.util.concurrent.TimeUnit.TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @Named("nimRetrofit")
    fun provideNimRetrofit(@Named("nimOkHttpClient") okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(NIM_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    @Named("jobSearchRetrofit")
    fun provideJobSearchRetrofit(@Named("jobSearchOkHttpClient") okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(JOB_SEARCH_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    @Named("nimOkHttpClient")
    fun provideNimOkHttpClient(): OkHttpClient {
        return provideOkHttpClient()
    }

    @Provides
    @Singleton
    @Named("jobSearchOkHttpClient")
    fun provideJobSearchOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideNimApiService(@Named("nimRetrofit") retrofit: Retrofit): NimApiService {
        return retrofit.create(NimApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideJobSearchApiService(@Named("jobSearchRetrofit") retrofit: Retrofit): JobSearchApiService {
        return retrofit.create(JobSearchApiService::class.java)
    }
}