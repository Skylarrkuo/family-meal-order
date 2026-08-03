package com.starin.qin.deux.nativeapp

import android.app.Application
import com.starin.qin.deux.nativeapp.data.AppContainer

class DeuxApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
