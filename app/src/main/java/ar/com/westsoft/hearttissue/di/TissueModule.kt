package ar.com.westsoft.hearttissue.di

import ar.com.westsoft.hearttissue.dominio.Tissue
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TissueModule {

    private const val DEFAULT_COLS = 20
    private const val DEFAULT_ROWS = 20

    @Provides
    @Singleton
    fun provideTissue(): Tissue = Tissue(
        colCount = DEFAULT_COLS,
        rowCount = DEFAULT_ROWS
    )
}
