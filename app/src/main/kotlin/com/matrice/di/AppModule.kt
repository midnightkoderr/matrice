package com.matrice.di

import com.matrice.ui.scanner.QrImageReader
import com.matrice.ui.scanner.ScannerViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { QrImageReader(androidContext().contentResolver) }
    viewModel {
        val imageReader = get<QrImageReader>()
        ScannerViewModel(readImage = imageReader::read)
    }
}
