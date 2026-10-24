package com.danieltifui.punga.di

import com.danieltifui.punga.data.ai.LiteRtMerchantClassifier
import com.danieltifui.punga.data.pdf.PdfBoxTextReader
import com.danieltifui.punga.domain.categorization.MerchantClassifier
import com.danieltifui.punga.domain.parser.BrdStatementParser
import com.danieltifui.punga.domain.parser.StatementParser
import com.danieltifui.punga.domain.pdf.PdfTextReader
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ImportModule {

    @Binds
    abstract fun bindPdfTextReader(impl: PdfBoxTextReader): PdfTextReader

    @Binds
    abstract fun bindMerchantClassifier(impl: LiteRtMerchantClassifier): MerchantClassifier

    companion object {
        // Dacă BrdStatementParser e `object` la tine, scrie fără paranteze.
        @Provides
        fun provideStatementParser(): StatementParser = BrdStatementParser()
    }
}