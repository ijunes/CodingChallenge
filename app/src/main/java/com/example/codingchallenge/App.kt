package com.example.codingchallenge

import android.app.Application
import com.example.codingchallenge.di.networkModule
import com.example.codingchallenge.di.viewModelModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@App)
            modules(networkModule, viewModelModule)
        }
    }
}
