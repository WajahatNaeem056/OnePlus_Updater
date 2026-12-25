package com.wajahatnaeem.oneplusupdater

import android.app.Application
import com.wajahatnaeem.oneplusupdater.flasher.Str

/** Sets up Str before any service or worker needs a string. */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Str.init(this)
    }
}
