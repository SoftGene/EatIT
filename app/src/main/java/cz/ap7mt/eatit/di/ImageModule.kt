package cz.ap7mt.eatit.di

import android.content.Context
import coil3.ImageLoader
import cz.ap7mt.eatit.data.remote.createProductImageLoader
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

/** Loads product photos. Apart from NetworkModule, so UI tests can replace it with photos made on the spot. */
@Module
@InstallIn(SingletonComponent::class)
object ImageModule {

    @Provides
    @Singleton
    fun provideImageLoader(@ApplicationContext context: Context, client: OkHttpClient): ImageLoader =
        createProductImageLoader(context, client)
}
