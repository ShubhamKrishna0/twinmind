package com.voicerecording.app.di

import android.content.Context
import androidx.room.Room
import com.voicerecording.app.BuildConfig
import com.voicerecording.app.data.local.AppDatabase
import com.voicerecording.app.data.local.dao.*
import com.voicerecording.app.data.remote.api.MockLLMService
import com.voicerecording.app.data.remote.api.MockTranscriptionService
import com.voicerecording.app.data.remote.api.OpenAILlmService
import com.voicerecording.app.data.remote.api.OpenAITranscriptionService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        ).build()
    }
    
    @Provides
    fun provideMeetingSessionDao(db: AppDatabase): MeetingSessionDao = db.meetingSessionDao()
    
    @Provides
    fun provideAudioChunkDao(db: AppDatabase): AudioChunkDao = db.audioChunkDao()
    
    @Provides
    fun provideTranscriptDao(db: AppDatabase): TranscriptDao = db.transcriptDao()
    
    @Provides
    fun provideSummaryDao(db: AppDatabase): SummaryDao = db.summaryDao()
    
    @Provides
    @Singleton
    fun provideMockTranscriptionService(): MockTranscriptionService {
        return MockTranscriptionService()
    }
    
    @Provides
    @Singleton
    fun provideMockLLMService(): MockLLMService {
        return MockLLMService()
    }

    @Provides
    @Singleton
    fun provideOpenAITranscriptionService(): OpenAITranscriptionService {
        return provideOpenAIRetrofit()
            .create(OpenAITranscriptionService::class.java)
    }

    @Provides
    @Singleton
    fun provideOpenAILlmService(): OpenAILlmService {
        return provideOpenAIRetrofit()
            .create(OpenAILlmService::class.java)
    }

    private fun provideOpenAIRetrofit(): Retrofit {
        val authInterceptor = Interceptor { chain ->
            val requestBuilder = chain.request().newBuilder()
            val key = BuildConfig.OPENAI_API_KEY
            if (key.isNotBlank() && !key.contains("your_openai_key_here", ignoreCase = true)) {
                requestBuilder.addHeader("Authorization", "Bearer $key")
            }
            chain.proceed(requestBuilder.build())
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.openai.com/v1/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
