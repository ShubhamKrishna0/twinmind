package com.voicerecording.app.di

import android.content.Context
import com.voicerecording.app.service.AudioCaptureManager
import com.voicerecording.app.service.AudioFocusManager
import com.voicerecording.app.service.PhoneStateMonitor
import com.voicerecording.app.service.StorageMonitor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ServiceModule {
    
    @Provides
    @Singleton
    fun provideAudioCaptureManager(
        @ApplicationContext context: Context
    ): AudioCaptureManager {
        return AudioCaptureManager(context)
    }
    
    @Provides
    @Singleton
    fun provideAudioFocusManager(
        @ApplicationContext context: Context
    ): AudioFocusManager {
        return AudioFocusManager(context)
    }
    
    @Provides
    @Singleton
    fun providePhoneStateMonitor(
        @ApplicationContext context: Context
    ): PhoneStateMonitor {
        return PhoneStateMonitor(context)
    }
    
    @Provides
    @Singleton
    fun provideStorageMonitor(
        @ApplicationContext context: Context
    ): StorageMonitor {
        return StorageMonitor(context)
    }
}
