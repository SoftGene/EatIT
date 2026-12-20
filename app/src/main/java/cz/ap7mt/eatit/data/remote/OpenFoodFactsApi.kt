package cz.ap7mt.eatit.data.remote

import cz.ap7mt.eatit.data.remote.dto.ProductResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Open Food Facts REST API, read only. An unknown barcode answers HTTP 404,
 * which Retrofit turns into an HttpException.
 */
interface OpenFoodFactsApi {

    @GET("api/v2/product/{barcode}")
    suspend fun getProduct(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = FIELDS,
    ): ProductResponseDto

    companion object {
        const val BASE_URL = "https://world.openfoodfacts.org/"

        /** Asking only for these keeps the answer small (a full product is tens of kilobytes). */
        const val FIELDS = "code,product_name,product_name_cs,brands,image_front_small_url"
    }
}
