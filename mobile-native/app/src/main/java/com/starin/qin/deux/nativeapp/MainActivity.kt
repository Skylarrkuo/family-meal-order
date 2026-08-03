package com.starin.qin.deux.nativeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.starin.qin.deux.nativeapp.ui.DeuxApp
import com.starin.qin.deux.nativeapp.ui.DeuxViewModel
import com.starin.qin.deux.nativeapp.ui.DeuxViewModelFactory
import com.starin.qin.deux.nativeapp.ui.theme.DeuxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as DeuxApplication).container
        setContent {
            DeuxTheme {
                val viewModel: DeuxViewModel = viewModel(
                    factory = DeuxViewModelFactory(container.sessionRepository),
                )
                DeuxApp(viewModel)
            }
        }
    }
}
