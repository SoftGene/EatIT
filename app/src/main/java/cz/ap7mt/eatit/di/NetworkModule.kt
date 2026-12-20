package cz.ap7mt.eatit.di

import cz.ap7mt.eatit.BuildConfig
import cz.ap7mt.eatit.data.remote.OpenFoodFactsApi
import cz.ap7mt.eatit.data.remote.UserAgentInterceptor
import cz.ap7mt.eatit.data.remote.createOpenFoodFactsApi
import cz.ap7mt.eatit.data.remote.openFoodFactsUserAgent
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/** The HTTP client and the Open Food Facts API. */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .addInterceptor(UserAgentInterceptor(openFoodFactsUserAgent(BuildConfig.VERSION_NAME, BuildConfig.REPOSITORY_URL)))
            .callTimeout(15, TimeUnit.SECONDS)
        // Request lines in Logcat help while developing; a release build logs nothing.
        if (BuildConfig.DEBUG) {
            builder.addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
        }
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideOpenFoodFactsApi(client: OkHttpClient): OpenFoodFactsApi =
        createOpenFoodFactsApi(OpenFoodFactsApi.BASE_URL, client)
}
