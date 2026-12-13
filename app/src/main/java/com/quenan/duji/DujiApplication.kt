package com.quenan.duji

import android.app.Application
import com.quenan.duji.data.AppContainer

class DujiApplication : Application() {
    internal val container by lazy { AppContainer(this) }
}
