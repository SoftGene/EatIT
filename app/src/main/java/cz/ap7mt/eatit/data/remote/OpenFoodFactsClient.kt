package cz.ap7mt.eatit.data.remote

import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Puts the same User-Agent on every request. */
class UserAgentInterceptor(private val userAgent: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(chain.request().newBuilder().header("User-Agent", userAgent).build())
}

/** Open Food Facts asks apps to name themselves and a contact: "AppName/Version (contact)". */
fun openFoodFactsUserAgent(versionName: String, contactUrl: String): String = "EatIT/$versionName ($contactUrl)"

/** OFF answers carry many keys we do not ask for or use; they are skipped, not an error. */
val openFoodFactsJson = Json { ignoreUnknownKeys = true }

/** Builds the API on top of [client]; tests pass the address of their local server as [baseUrl]. */
fun createOpenFoodFactsApi(baseUrl: String, client: OkHttpClient): OpenFoodFactsApi =
    Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(openFoodFactsJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(OpenFoodFactsApi::class.java)
