package com.matrice.di

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.matrice.data.local.AppDatabase
import com.matrice.data.local.JsonBackupManager
import com.matrice.data.local.QrRepositoryImpl
import com.matrice.data.local.SettingsRepositoryImpl
import com.matrice.domain.repository.QrRepository
import com.matrice.domain.repository.SettingsRepository
import com.matrice.ui.editor.EditorViewModel
import com.matrice.ui.editor.QrBitmapExporter
import com.matrice.ui.history.HistoryViewModel
import com.matrice.ui.scanner.QrImageReader
import com.matrice.ui.scanner.ScannerViewModel
import com.matrice.ui.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { AppDatabase.create(androidContext()) }
    single<QrRepository> { QrRepositoryImpl(get<AppDatabase>().qrDao()) }
    single<SettingsRepository> {
        val context = androidContext()
        SettingsRepositoryImpl(
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                produceFile = { context.preferencesDataStoreFile("settings") },
            ),
        )
    }
    single { JsonBackupManager(androidContext().contentResolver, get()) }
    single { QrImageReader(androidContext().contentResolver) }
    single { QrBitmapExporter(androidContext()) }
    viewModel {
        val exporter = get<QrBitmapExporter>()
        EditorViewModel(
            loadLogo = exporter::loadLogo,
            saveDesign = exporter::save,
            createShareFile = exporter::createShareFile,
            canScan = exporter::canScan,
            repository = get(),
        )
    }
    viewModel {
        val imageReader = get<QrImageReader>()
        ScannerViewModel(readImage = imageReader::read, repository = get())
    }
    viewModel { HistoryViewModel(get()) }
    viewModel {
        val backup = get<JsonBackupManager>()
        SettingsViewModel(
            settingsRepository = get(),
            qrRepository = get(),
            exportBackup = backup::exportTo,
            importBackup = backup::importFrom,
        )
    }
}
