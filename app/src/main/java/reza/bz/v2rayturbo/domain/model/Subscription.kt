package reza.bz.v2rayturbo.domain.model

data class Subscription(
    val id: String,
    val name: String,
    val url: String,
    val lastUpdatedAt: Long? = null,
    val profileHashes : Set<String> = emptySet()
)