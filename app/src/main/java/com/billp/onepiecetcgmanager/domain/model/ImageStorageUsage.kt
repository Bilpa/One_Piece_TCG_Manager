package com.billp.onepiecetcgmanager.domain.model

/** Space taken up by card images on the device. */
data class ImageStorageUsage(
    /** Images of owned cards, kept while the cards are in the collection. */
    val savedBytes: Long,
    /** Images of other cards, kept in a size-limited cache that can be cleared. */
    val cachedBytes: Long,
    /** The most the cache keeps before removing the least recently used images. */
    val cacheLimitBytes: Long,
)
