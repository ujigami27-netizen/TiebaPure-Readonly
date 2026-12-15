package dev.infinityf4p.tiebapure.core.media

import android.content.Context
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

internal object SharedMediaHttpClient {
    val instance: OkHttpClient by lazy { OkHttpClient() }
}

class OriginalImageLoader internal constructor(
    context: Context,
    client: OkHttpClient,
) {
    constructor(context: Context) : this(context.applicationContext, SharedMediaHttpClient.instance)

    private val cacheDirectory = File(context.applicationContext.cacheDir, "trusted-images")
    private val downloader = SecureMediaDownloader(
        directory = cacheDirectory,
        suppliedClient = client,
        maximumBytes = MAXIMUM_IMAGE_BYTES,
        kind = RemoteMediaKind.Image,
    )
    private val staleCleanupCompleted = AtomicBoolean(false)
    private val inFlightLocks = Array(LOCK_STRIPE_COUNT) { Mutex() }

    suspend fun load(
        url: String,
        onProgress: (Float) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        if (staleCleanupCompleted.compareAndSet(false, true)) {
            removeStaleTemporaryFiles(cacheDirectory)
        }
        OfflineMediaPolicy.resolve(url)?.let { local ->
            require(MediaFileSignatures.isSupportedImage(local)) { "Unsupported local image" }
            onProgress(1f)
            return@withContext local
        }
        require(MediaUrlPolicy.isAllowed(url)) { "Unsupported media URL" }
        val key = url.sha256()
        val destination = File(cacheDirectory, key)
        if (isValidCachedImage(destination)) {
            destination.setLastModified(System.currentTimeMillis())
            onProgress(1f)
            return@withContext destination
        }

        val lock = inFlightLocks[(key.hashCode() and Int.MAX_VALUE) % LOCK_STRIPE_COUNT]
        lock.withLock {
            if (isValidCachedImage(destination)) {
                destination.setLastModified(System.currentTimeMillis())
                onProgress(1f)
                return@withLock destination
            }
            destination.delete()

            val downloaded = downloader.download(url, onProgress)
            try {
                val committed = downloaded.lease.moveTo(destination)
                pruneMediaCache(
                    directory = cacheDirectory,
                    maximumBytes = MAXIMUM_IMAGE_CACHE_BYTES,
                    preserving = committed,
                )
                committed
            } catch (error: Throwable) {
                downloaded.lease.release()
                throw error
            }
        }
    }

    private fun isValidCachedImage(file: File): Boolean =
        file.isFile &&
            file.length() in 1..MAXIMUM_IMAGE_BYTES &&
            MediaFileSignatures.isSupportedImage(file)

    companion object {
        private const val MAXIMUM_IMAGE_BYTES = 96L * 1_024 * 1_024
        private const val MAXIMUM_IMAGE_CACHE_BYTES = 256L * 1_024 * 1_024
        private const val LOCK_STRIPE_COUNT = 64

        @Volatile
        private var sharedInstance: OriginalImageLoader? = null

        fun get(context: Context): OriginalImageLoader {
            val appContext = context.applicationContext
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: OriginalImageLoader(appContext, SharedMediaHttpClient.instance).also {
                    sharedInstance = it
                }
            }
        }
    }
}

/**
 * A validated private file for an explicit user-requested image save.
 * Copy it to MediaStore and always call [release] (or use [close]) afterwards.
 */
class DownloadedImageLease internal constructor(
    val file: File,
    val mimeType: String,
    val byteCount: Long,
    private val lease: TemporaryMediaFileLease,
) : AutoCloseable {
    fun release() = lease.release()

    override fun close() = release()
}

/** Fetches an image without exposing redirects or untrusted response bytes to DownloadManager. */
class SecureImageDownloadClient internal constructor(
    context: Context,
    client: OkHttpClient,
) {
    constructor(context: Context) : this(context.applicationContext, SharedMediaHttpClient.instance)

    private val directory = File(context.applicationContext.cacheDir, "image-exports")
    private val downloader = SecureMediaDownloader(
        directory = directory,
        suppliedClient = client,
        maximumBytes = MAXIMUM_IMAGE_BYTES,
        kind = RemoteMediaKind.Image,
    )
    private val staleCleanupCompleted = AtomicBoolean(false)

    suspend fun download(
        url: String,
        onProgress: (Float) -> Unit = {},
    ): DownloadedImageLease = withContext(Dispatchers.IO) {
        if (staleCleanupCompleted.compareAndSet(false, true)) {
            removeStaleTemporaryFiles(directory)
        }
        OfflineMediaPolicy.resolve(url)?.let { local ->
            val mimeType = MediaFileSignatures.imageMimeTypes.firstOrNull {
                MediaFileSignatures.matches(local, it, RemoteMediaKind.Image)
            } ?: throw IllegalArgumentException("Unsupported local image")
            val temporary = File.createTempFile("TiebaPure-", ".image", directory.apply { mkdirs() })
            local.copyTo(temporary, overwrite = true)
            onProgress(1f)
            return@withContext DownloadedImageLease(
                file = temporary,
                mimeType = mimeType,
                byteCount = temporary.length(),
                lease = TemporaryMediaFileLease(temporary),
            )
        }
        val downloaded = downloader.download(url, onProgress)
        DownloadedImageLease(
            file = downloaded.lease.file,
            mimeType = downloaded.mimeType,
            byteCount = downloaded.byteCount,
            lease = downloaded.lease,
        )
    }

    private companion object {
        const val MAXIMUM_IMAGE_BYTES = 96L * 1_024 * 1_024
    }
}

private fun pruneMediaCache(directory: File, maximumBytes: Long, preserving: File) {
    val cached = directory.listFiles()
        .orEmpty()
        .filter { it.isFile && it != preserving && !it.name.startsWith("TiebaPure-") }
        .sortedBy(File::lastModified)
    var totalBytes = directory.listFiles().orEmpty().filter(File::isFile).sumOf(File::length)
    for (candidate in cached) {
        if (totalBytes <= maximumBytes) break
        val size = candidate.length()
        if (candidate.delete()) totalBytes -= size
    }
}

private fun removeStaleTemporaryFiles(directory: File) {
    if (!directory.isDirectory && !directory.mkdirs()) return
    val cutoff = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(24)
    directory.listFiles().orEmpty()
        .filter { it.isFile && it.name.startsWith("TiebaPure-") && it.lastModified() < cutoff }
        .forEach(File::delete)
}

private fun String.sha256(): String = MessageDigest.getInstance("SHA-256")
    .digest(toByteArray())
    .joinToString("") { byte -> "%02x".format(byte) }
