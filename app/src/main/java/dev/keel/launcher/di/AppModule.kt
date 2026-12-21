package dev.keel.launcher.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dev.keel.launcher.repository.AppRepository
import dev.keel.launcher.repository.ThemeRepository
import javax.inject.Singleton

@Module
@Singleton
object AppModule {

    @Provides
    @Singleton
    fun provideContext(context: Context): Context = context

    @Provides
    @Singleton
    fun provideAppRepository(context: Context): AppRepository =
        AppRepository(context)

    @Provides
    @Singleton
    fun provideThemeRepository(context: Context): ThemeRepository =
        ThemeRepository(context)
}
