package reza.bz.v2rayturbo.data.remote

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import reza.bz.v2rayturbo.data.mapper.ConfigParser
import reza.bz.v2rayturbo.domain.model.ServerProfile
import java.net.HttpURLConnection
import java.net.URL

data class SubscriptionResult(
    val profiles: List<ServerProfile>,
    val totalLinks: Int,
    val invalidLinks: Int
)

object SubscriptionClient {

    private const val TIMEOUT = 20000

    suspend fun download(subscriptionUrl: String): SubscriptionResult =
        withContext(Dispatchers.IO) {

            require(
                subscriptionUrl.startsWith("https://", true) ||
                        subscriptionUrl.startsWith("http://", true)
            ) {
                "Not Validated Link"
            }

            val connection = URL(subscriptionUrl).openConnection()
                    as HttpURLConnection

            try {
                connection.apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT
                    readTimeout = TIMEOUT
                    instanceFollowRedirects = true
                    setRequestProperty(
                        "User-Agent",
                        "V2RayTurbo/1.0"
                    )
                    setRequestProperty(
                        "Accept",
                        "text/plain, */*"
                    )
                }

                val responseCode = connection.responseCode

                if (responseCode !in 200..299) {
                    throw Exception("Get Config Error $responseCode")
                }

                val content = connection.inputStream
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                    .trim()

                if (content.isBlank()) {
                    throw Exception("Empty Subscription Link")
                }


                val decodedContent = decodeContent(content)

                val links = decodedContent
                    .lines()
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .filter { !it.startsWith("#") }

                val profiles = links.mapNotNull { link ->
                    try {
                        ConfigParser.parse(link)
                    } catch (_: Exception) {
                        null
                    }
                }

                if (profiles.isEmpty()) {
                    throw Exception(
                        "هیچ کانفیگ معتبری در اشتراک پیدا نشد"
                    )
                }

                SubscriptionResult(
                    profiles = profiles,
                    totalLinks = links.size,
                    invalidLinks = links.size - profiles.size
                )

            } finally {
                connection.disconnect()
            }
        }

    private fun decodeContent(content: String): String {
        val supportedSchemes = listOf(
            "vmess://",
            "vless://",
            "trojan://",
            "ss://",
            "socks://",
            "socks5://",
            "http://",
            "https://"
        )

        if (supportedSchemes.any {
                content.contains(it, ignoreCase = true)
            }
        ) {
            return content
        }

        return try {
            val decoded = Base64.decode(
                content,
                Base64.DEFAULT
            ).toString(Charsets.UTF_8)

            if (supportedSchemes.any {
                    decoded.contains(it, ignoreCase = true)
                }
            ) {
                decoded
            } else {
                content
            }
        } catch (_: Exception) {
            content
        }
    }
}