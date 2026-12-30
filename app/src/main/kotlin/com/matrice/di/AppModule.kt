package com.matrice.di

import com.matrice.ui.editor.EditorViewModel
import com.matrice.ui.editor.QrBitmapExporter
import com.matrice.ui.scanner.QrImageReader
import com.matrice.ui.scanner.ScannerViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { QrImageReader(androidContext().contentResolver) }
    single { QrBitmapExporter(androidContext()) }
    viewModel {
        val exporter = get<QrBitmapExporter>()
        EditorViewModel(
            loadLogo = exporter::loadLogo,
            saveDesign = exporter::save,
            createShareFile = exporter::createShareFile,
        )
    }
    viewModel {
        val imageReader = get<QrImageReader>()
        ScannerViewModel(readImage = imageReader::read)
    }
}
