package com.billp.onepiecetcgmanager.domain.repository

import com.billp.onepiecetcgmanager.domain.model.ImageStorageUsage

/** The card images stored on the device. */
interface ImageStorageRepository {

    suspend fun usage(): ImageStorageUsage

    /** Deletes the cached images. Saved images of owned cards are kept. */
    suspend fun clearCache()
}
