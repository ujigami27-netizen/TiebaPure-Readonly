package dev.infinityf4p.tiebapure.core.media

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/**
 * Shared OkHttpClient singleton for media downloaders (images, emoticons, video, voice)
 * so connection pools and dispatcher threads are reused across components instead of
 * spawning independent OkHttpClient instances per downloader.
 */
object SharedMediaHttpClient {
    val instance: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
