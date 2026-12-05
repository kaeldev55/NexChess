package com.nexchess.app

import android.app.Application
import com.nexchess.app.di.AppContainer

class NexChessApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
