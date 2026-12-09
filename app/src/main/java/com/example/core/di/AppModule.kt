package com.example.core.di

import android.content.Context
import com.example.core.ai.TricolourAiService
import com.example.core.data.CategoryDao
import com.example.core.data.CategoryRepository
import com.example.core.data.DesignDao
import com.example.core.data.DesignRepository
import com.example.core.data.OfflineFirstCategoryRepository
import com.example.core.data.OfflineFirstDesignRepository
import com.example.core.data.OfflineFirstPaletteRepository
import com.example.core.data.PaletteDao
import com.example.core.data.PaletteRepository
import com.example.core.data.UserPreferencesRepository
import com.example.core.export.ArtworkExportManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDesignRepository(
        @ApplicationContext context: Context,
        designDao: DesignDao,
        categoryDao: CategoryDao,
        paletteDao: PaletteDao
    ): DesignRepository = OfflineFirstDesignRepository(context, designDao, categoryDao, paletteDao)

    @Provides
    @Singleton
    fun provideCategoryRepository(
        categoryDao: CategoryDao
    ): CategoryRepository = OfflineFirstCategoryRepository(categoryDao)

    @Provides
    @Singleton
    fun providePaletteRepository(
        paletteDao: PaletteDao
    ): PaletteRepository = OfflineFirstPaletteRepository(paletteDao)

    @Provides
    @Singleton
    fun provideUserPreferencesRepository(
        @ApplicationContext context: Context
    ): UserPreferencesRepository = UserPreferencesRepository(context)

    @Provides
    @Singleton
    fun provideArtworkExportManager(
        @ApplicationContext context: Context
    ): ArtworkExportManager = ArtworkExportManager(context)

    @Provides
    @Singleton
    fun provideTricolourAiService(): TricolourAiService = TricolourAiService()
}
