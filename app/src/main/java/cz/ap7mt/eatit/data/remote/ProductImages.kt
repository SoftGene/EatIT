package cz.ap7mt.eatit.data.remote

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.serviceLoaderEnabled
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath

/**
 * Coil on top of the [client] of the Open Food Facts API, so photos are asked for with the same
 * User-Agent and over HTTPS only. A downloaded photo stays in the cache folder of the app and is
 * shown from there without a connection; Android may empty that folder when space runs out.
 */
fun createProductImageLoader(context: Context, client: OkHttpClient): ImageLoader =
    ImageLoader.Builder(context)
        // Otherwise Coil also adds a network client of its own, without our User-Agent.
        .serviceLoaderEnabled(false)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("product_photos").toOkioPath())
                .maxSizeBytes(MAX_CACHE_BYTES)
                .build()
        }
        .build()

/** A small OFF photo has about 10 kB, so this is enough for a couple of thousand products. */
private const val MAX_CACHE_BYTES = 20L * 1024 * 1024
