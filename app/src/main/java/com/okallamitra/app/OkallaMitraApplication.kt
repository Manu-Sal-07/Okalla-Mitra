package com.okallamitra.app

import android.app.Application
import com.okallamitra.app.i18n.AppLanguage
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class OkallaMitraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLanguage.load(this)
    }
}
