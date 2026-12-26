package cz.ap7mt.eatit.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ImageLoader
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList

/** The real image loader and its cache; only the server behind OkHttp is made up. */
@RunWith(AndroidJUnit4::class)
class ProductImageLoaderTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val userAgents = CopyOnWriteArrayList<String?>()

    @Volatile
    private var isOffline = false

    private val client = OkHttpClient.Builder()
        .addInterceptor(UserAgentInterceptor("EatIT/test"))
        .addInterceptor { chain ->
            userAgents += chain.request().header("User-Agent")
            if (isOffline) throw IOException("offline")
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .header("Cache-Control", "no-store")
                .body(png().toResponseBody("image/png".toMediaType()))
                .build()
        }
        .build()

    private fun png(): ByteArray {
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    private fun ImageLoader.load(url: String) = runBlocking {
        execute(ImageRequest.Builder(context).data(url).build())
    }

    /** What a new start of the app has: an empty memory, but the files of the last run. */
    private fun restartedLoader(): ImageLoader = createProductImageLoader(context, client)

    @Before
    fun emptyCache() {
        val loader = restartedLoader()
        loader.diskCache?.clear()
        loader.shutdown()
    }

    @Test
    fun downloadsPhotoWithTheUserAgentOfTheApp() {
        val result = restartedLoader().load(URL)

        assertTrue("$result", result is SuccessResult)
        assertEquals(listOf("EatIT/test"), userAgents.toList())
    }

    @Test
    fun photoSeenOnceIsThereOffline() {
        restartedLoader().run {
            load(URL)
            shutdown()
        }
        isOffline = true

        val result = restartedLoader().load(URL)

        assertTrue("$result", result is SuccessResult)
        assertEquals("only the first load asks the server", 1, userAgents.size)
    }

    @Test
    fun photoNeverSeenIsAnErrorOffline() {
        isOffline = true

        val result = restartedLoader().load(URL)

        assertEquals("offline", (result as? ErrorResult)?.throwable?.message)
    }

    private companion object {
        const val URL = "https://images.openfoodfacts.org/images/products/test.200.jpg"
    }
}
