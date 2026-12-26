package cz.ap7mt.eatit.di

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.request.SuccessResult
import coil3.serviceLoaderEnabled
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** UI tests never download photos: every one of them comes from [FakeProductPhotos]. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ImageModule::class])
object TestImageModule {

    @Provides
    @Singleton
    fun provideImageLoader(@ApplicationContext context: Context, photos: FakeProductPhotos): ImageLoader =
        ImageLoader.Builder(context)
            .serviceLoaderEnabled(false)
            .components { add(photos) }
            .build()
}

/** Answers before Coil gets to the network: each address gives a [COLOR] rectangle, or an error when [isOffline]. */
@Singleton
class FakeProductPhotos @Inject constructor() : Interceptor {

    @Volatile
    var isOffline = false

    /** False keeps every photo loading until it turns true. */
    val mayFinish = MutableStateFlow(true)

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        mayFinish.first { it }
        if (isOffline) return ErrorResult(image = null, request = chain.request, throwable = IOException("offline"))
        return SuccessResult(ColorDrawable(COLOR).asImage(), chain.request, DataSource.NETWORK)
    }

    companion object {
        /** Not a colour of the theme, so it can only come from the photo. */
        const val COLOR = Color.MAGENTA
    }
}
