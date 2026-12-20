package com.billp.onepiecetcgmanager.data.scanner.di

import com.billp.onepiecetcgmanager.data.scanner.CardTextRecognizer
import com.billp.onepiecetcgmanager.data.scanner.MlKitCardTextRecognizer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface ScannerModule {

    @Binds
    fun bindCardTextRecognizer(recognizer: MlKitCardTextRecognizer): CardTextRecognizer
}
