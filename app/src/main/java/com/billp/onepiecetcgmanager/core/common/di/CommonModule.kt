package com.billp.onepiecetcgmanager.core.common.di

import com.billp.onepiecetcgmanager.core.common.IdGenerator
import com.billp.onepiecetcgmanager.core.common.UuidIdGenerator
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
abstract class CommonModule {

    @Binds
    abstract fun bindIdGenerator(generator: UuidIdGenerator): IdGenerator

    companion object {
        @Provides
        fun provideClock(): Clock = Clock.systemUTC()
    }
}
