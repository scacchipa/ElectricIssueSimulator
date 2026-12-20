package ar.com.westsoft.hearttissue.di

import ar.com.westsoft.hearttissue.dominio.Tissue
import ar.com.westsoft.hearttissue.model.TissueModel
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TissueModule {

    @Provides
    @Singleton
    fun provideTissue(): Tissue = Tissue(
        colCount = TissueModel.DEFAULT_COLS,
        rowCount = TissueModel.DEFAULT_ROWS
    )
}
