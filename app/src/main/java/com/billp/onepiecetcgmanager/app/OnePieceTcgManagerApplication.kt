package com.billp.onepiecetcgmanager.app

import android.app.Application
import com.billp.onepiecetcgmanager.core.common.di.ApplicationScope
import com.billp.onepiecetcgmanager.domain.usecase.EnsureCatalogImported
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Application entry point; hosts the Hilt dependency graph. */
@HiltAndroidApp
class OnePieceTcgManagerApplication : Application() {

    @Inject
    lateinit var ensureCatalogImported: EnsureCatalogImported

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        // Imports the bundled catalog on first launch and after an app update with a newer one.
        applicationScope.launch { ensureCatalogImported() }
    }
}
