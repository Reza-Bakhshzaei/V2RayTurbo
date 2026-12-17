package reza.bz.v2rayturbo.feature.speedtest

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Random
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class SpeedTestEngine {

    companion object {
        private const val TEST_DURATION_MS = 30_000L

        private const val DOWNLOAD_CHUNK_SIZE = 128 * 1024
        private const val UPLOAD_CHUNK_SIZE = 16 * 1024

        private const val PING_URL =
            "https://speed.cloudflare.com/__down?bytes=0"

        private const val DOWNLOAD_BASE_URL =
            "https://speed.cloudflare.com/__down?bytes=$DOWNLOAD_CHUNK_SIZE"

        private const val UPLOAD_BASE_URL =
            "https://speed.cloudflare.com/__up?bytes=$UPLOAD_CHUNK_SIZE"

        private const val CONNECT_TIMEOUT = 10_000
        private const val MAX_CONSECUTIVE_ERRORS = 3
    }

    private fun configureConnection(
        connection: HttpURLConnection,
        remainingMs: Long
    ) {
        connection.connectTimeout = minOf(
            remainingMs.coerceAtLeast(1L),
            15_000L
        ).toInt()
        connection.readTimeout = minOf(
            remainingMs.coerceAtLeast(1L),
            30_000L
        ).toInt()

        connection.useCaches = false

        connection.setRequestProperty(
            "Accept-Encoding",
            "identity"
        )

        connection.setRequestProperty(
            "Cache-Control",
            "no-cache"
        )
    }

    private fun calculateMbps(
        bytes: Long,
        elapsedSeconds: Double
    ): Double {
        return if (elapsedSeconds > 0) {
            bytes * 8.0 / elapsedSeconds / 1_000_000.0
        } else {
            0.0
        }
    }

    private fun remainingTime(
        deadline: Long
    ): Long {
        return max(
            0L,
            (deadline - System.nanoTime()) / 1_000_000L
        )
    }

    /**
     * HTTP latency and jitter.
     * This is not ICMP ping.
     */
    suspend fun measurePing(): Pair<Long, Long> =
        withContext(Dispatchers.IO) {

            val samples = mutableListOf<Long>()

            repeat(6) { index ->

                coroutineContext.ensureActive()

                val connection =
                    URL(PING_URL).openConnection() as HttpURLConnection

                try {
                    connection.requestMethod = "GET"
                    configureConnection(connection, 10_000L)

                    val start = System.nanoTime()

                    val responseCode = connection.responseCode

                    require(responseCode in 200..299) {
                        "Ping server returned HTTP $responseCode"
                    }

                    connection.inputStream.use { input ->
                        val buffer = ByteArray(1024)

                        while (input.read(buffer) != -1) {
                            coroutineContext.ensureActive()
                        }
                    }

                    val elapsed =
                        (System.nanoTime() - start) / 1_000_000L

                    if (index > 0) {
                        samples.add(elapsed)
                    }

                } finally {
                    connection.disconnect()
                }
            }

            require(samples.size >= 3) {
                "Unable to measure network latency."
            }

            val ping = samples.average().toLong()

            val jitter = samples
                .zipWithNext { first, second ->
                    abs(first - second)
                }
                .average()
                .toLong()

            ping to jitter
        }

    /**
     * Continuous download test for 30 seconds.
     */
    suspend fun measureDownload(
        onProgress: (Double) -> Unit
    ): Double = withContext(Dispatchers.IO) {

        val start = System.nanoTime()
        val deadline =
            start + TEST_DURATION_MS * 1_000_000L
        var totalBytes = 0L
        var consecutiveErrors = 0

        while (remainingTime(deadline) > 0) {

            coroutineContext.ensureActive()

            val remaining = remainingTime(deadline)

            val connection =
                URL(DOWNLOAD_BASE_URL).openConnection()
                        as HttpURLConnection

            var requestBytes = 0L

            try {
                connection.requestMethod = "GET"

                configureConnection(connection, remaining)

                val responseCode = connection.responseCode

                if (responseCode !in 200..299) {
                    throw IOException(
                        "Download server returned HTTP $responseCode"
                    )
                }

                val encoding =
                    connection.getHeaderField("Content-Encoding")

                if (
                    !encoding.isNullOrBlank() &&
                    !encoding.equals("identity", true)
                ) {
                    throw IOException(
                        "Unexpected download encoding: $encoding"
                    )
                }

                connection.inputStream.use { input ->

                    val buffer = ByteArray(32 * 1024)

                    while (
                        requestBytes < DOWNLOAD_CHUNK_SIZE &&
                        remainingTime(deadline) > 0
                    ) {
                        coroutineContext.ensureActive()

                        val count = input.read(
                            buffer,
                            0,
                            min(
                                buffer.size,
                                DOWNLOAD_CHUNK_SIZE - requestBytes.toInt()
                            )
                        )

                        if (count == -1) break

                        if (count > 0) {
                            requestBytes += count
                            totalBytes += count
                        }
                    }
                }

                consecutiveErrors = 0

            } catch (e: CancellationException) {
                throw e

            } catch (e: IOException) {

                coroutineContext.ensureActive()

                consecutiveErrors++

                if (remainingTime(deadline) <= 0) {
                    break
                }

                if (consecutiveErrors >= MAX_CONSECUTIVE_ERRORS) {
                    throw IOException(
                        "Download failed: ${e.message}",
                        e
                    )
                }

            } finally {
                connection.disconnect()
            }

            val elapsed =
                (System.nanoTime() - start) / 1_000_000_000.0

            onProgress(calculateMbps(totalBytes, elapsed))
        }

        coroutineContext.ensureActive()

        val elapsed =
            (System.nanoTime() - start) / 1_000_000_000.0

        if (totalBytes <= 0L) {
            throw IOException("No download data received.")
        }

        calculateMbps(totalBytes, elapsed)
    }

    /**
     * Continuous upload test for 30 seconds.
     */
    suspend fun measureUpload(
        onProgress: (Double) -> Unit
    ): Double = withContext(Dispatchers.IO) {

        val start = System.nanoTime()
        val deadline = start + TEST_DURATION_MS * 1_000_000L

        var totalBytes = 0L
        var consecutiveErrors = 0
        var lastError: String? = null

        val random = Random(12345L)
        val buffer = ByteArray(UPLOAD_CHUNK_SIZE)

        while (remainingTime(deadline) > 0) {

            coroutineContext.ensureActive()

            val remaining = remainingTime(deadline)

            val connection =
                URL(UPLOAD_BASE_URL).openConnection() as HttpURLConnection

            try {
                connection.requestMethod = "POST"
                connection.doOutput = true

                configureConnection(connection, remaining)

                connection.setRequestProperty(
                    "Content-Type",
                    "application/octet-stream"
                )

                connection.setFixedLengthStreamingMode(UPLOAD_CHUNK_SIZE)

                random.nextBytes(buffer)

                connection.outputStream.use { output ->
                    output.write(buffer)
                    output.flush()
                }

                coroutineContext.ensureActive()

                val responseCode = connection.responseCode

                if (responseCode !in 200..299) {
                    throw IOException(
                        "Upload server returned HTTP $responseCode"
                    )
                }

                connection.inputStream.use { input ->
                    val responseBuffer = ByteArray(1024)

                    while (input.read(responseBuffer) != -1) {
                        coroutineContext.ensureActive()
                    }
                }

                totalBytes += UPLOAD_CHUNK_SIZE
                consecutiveErrors = 0
                lastError = null

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                coroutineContext.ensureActive()

                lastError = "${e.javaClass.simpleName}: ${e.message}"
                consecutiveErrors++

                if (consecutiveErrors >= MAX_CONSECUTIVE_ERRORS) {
                    throw IOException(
                        "Upload failed after $consecutiveErrors attempts. " +
                                "Last error: $lastError",
                        e
                    )
                }

            } finally {
                connection.disconnect()
            }

            val elapsed =
                (System.nanoTime() - start) / 1_000_000_000.0

            onProgress(calculateMbps(totalBytes, elapsed))
        }

        coroutineContext.ensureActive()

        val elapsed =
            (System.nanoTime() - start) / 1_000_000_000.0

        if (totalBytes <= 0L) {
            throw IOException(
                "No upload data transferred. Last error: " +
                        (lastError ?: "No successful upload request.")
            )
        }

        calculateMbps(totalBytes, elapsed)
    }
}