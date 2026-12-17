package com.billp.onepiecetcgmanager.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.billp.onepiecetcgmanager.core.common.di.ApplicationScope
import com.billp.onepiecetcgmanager.data.catalog.remote.CatalogUpdateScheduler
import com.billp.onepiecetcgmanager.data.images.SavedImageSyncScheduler
import com.billp.onepiecetcgmanager.domain.usecase.EnsureCatalogImported
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Application entry point; hosts the Hilt dependency graph and supplies the app's image loader
 * and WorkManager configuration.
 */
@HiltAndroidApp
class OnePieceTcgManagerApplication : Application(), SingletonImageLoader.Factory,
    Configuration.Provider {

    @Inject
    lateinit var ensureCatalogImported: EnsureCatalogImported

    @Inject
    lateinit var savedImageSyncScheduler: SavedImageSyncScheduler

    @Inject
    lateinit var catalogUpdateScheduler: CatalogUpdateScheduler

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    /** Built on the first image request rather than at startup. */
    @Inject
    lateinit var imageLoader: Lazy<ImageLoader>

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Imports the bundled catalog on first launch and after an app update with a newer one.
        applicationScope.launch { ensureCatalogImported() }
        // Saves the images of owned cards on the device and removes those of cards no longer owned.
        applicationScope.launch { savedImageSyncScheduler.keepImagesInSync() }
        // Checks weekly for a newer published catalog.
        applicationScope.launch { catalogUpdateScheduler.schedule() }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader = imageLoader.get()
}
