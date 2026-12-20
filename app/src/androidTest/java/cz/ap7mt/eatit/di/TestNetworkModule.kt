package cz.ap7mt.eatit.di

import cz.ap7mt.eatit.data.remote.OpenFoodFactsApi
import cz.ap7mt.eatit.data.remote.dto.ProductDto
import cz.ap7mt.eatit.data.remote.dto.ProductResponseDto
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** UI tests never reach the real Open Food Facts: they talk to [FakeOpenFoodFactsApi]. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [NetworkModule::class])
object TestNetworkModule {

    @Provides
    fun provideOpenFoodFactsApi(fake: FakeOpenFoodFactsApi): OpenFoodFactsApi = fake
}

/** Answers like OFF from [products]; an unknown barcode is HTTP 404. Set [failure] to simulate errors. */
@Singleton
class FakeOpenFoodFactsApi @Inject constructor() : OpenFoodFactsApi {

    val products = ConcurrentHashMap<String, ProductDto>()

    @Volatile
    var failure: Exception? = null

    override suspend fun getProduct(barcode: String, fields: String): ProductResponseDto {
        failure?.let { throw it }
        val product = products[barcode]
            ?: throw HttpException(Response.error<ProductResponseDto>(404, "".toResponseBody()))
        return ProductResponseDto(code = barcode, status = 1, product = product)
    }
}
