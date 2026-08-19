package com.example.breadcrumbs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import coil3.SingletonImageLoader
import com.example.breadcrumbs.utils.ImageLoading
import com.example.breadcrumbs.viewmodels.LocalAppState
import com.example.breadcrumbs.viewmodels.rememberAppState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        SingletonImageLoader.setSafe {
            ImageLoading.createImageLoader(this@MainActivity)
        }

        setContent {
            val appState = rememberAppState()

            CompositionLocalProvider(LocalAppState provides appState) {
                App()
            }
        }
    }
}