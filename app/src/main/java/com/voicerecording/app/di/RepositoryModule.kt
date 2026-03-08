package com.voicerecording.app.di

import com.voicerecording.app.data.repository.MeetingRepositoryImpl
import com.voicerecording.app.data.repository.SummaryRepositoryImpl
import com.voicerecording.app.data.repository.TranscriptionRepositoryImpl
import com.voicerecording.app.domain.repository.MeetingRepository
import com.voicerecording.app.domain.repository.SummaryRepository
import com.voicerecording.app.domain.repository.TranscriptionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindMeetingRepository(
        impl: MeetingRepositoryImpl
    ): MeetingRepository
    
    @Binds
    @Singleton
    abstract fun bindTranscriptionRepository(
        impl: TranscriptionRepositoryImpl
    ): TranscriptionRepository
    
    @Binds
    @Singleton
    abstract fun bindSummaryRepository(
        impl: SummaryRepositoryImpl
    ): SummaryRepository
}
