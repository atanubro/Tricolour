package com.example.core.di

import android.content.Context
import com.example.core.data.AppDatabase
import com.example.core.data.CategoryDao
import com.example.core.data.DesignDao
import com.example.core.data.PaletteDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideDesignDao(database: AppDatabase): DesignDao {
        return database.designDao()
    }

    @Provides
    @Singleton
    fun provideCategoryDao(database: AppDatabase): CategoryDao {
        return database.categoryDao()
    }

    @Provides
    @Singleton
    fun providePaletteDao(database: AppDatabase): PaletteDao {
        return database.paletteDao()
    }
}
