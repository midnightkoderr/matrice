package com.matrice

import android.app.Application
import com.matrice.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MatriceApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MatriceApplication)
            modules(appModule)
        }
    }
}
