package id.langganin.unduhin.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import id.langganin.unduhin.data.repository.DownloadRepository
import id.langganin.unduhin.data.repository.DownloadRepositoryImpl
import id.langganin.unduhin.data.settings.SettingsRepository
import id.langganin.unduhin.data.settings.SettingsRepositoryImpl
import id.langganin.unduhin.domain.extractor.MediaExtractor
import id.langganin.unduhin.domain.extractor.YtDlpExtractor
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {

    @Binds
    @Singleton
    abstract fun bindMediaExtractor(impl: YtDlpExtractor): MediaExtractor

    @Binds
    @Singleton
    abstract fun bindDownloadRepository(impl: DownloadRepositoryImpl): DownloadRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
