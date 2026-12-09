package com.example.core.base

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable

/**
 * Base Activity standardizing edge-to-edge layout and pre-UI startup hooks
 * across the application.
 */
abstract class BaseActivity : ComponentActivity() {

    /**
     * Runs immediately after super.onCreate(), strictly before enableEdgeToEdge(),
     * Compose UI mounting, or ViewModel initialization.
     */
    protected open fun onBeforeContent(savedInstanceState: Bundle?) = Unit

    @Composable
    protected abstract fun Content()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBeforeContent(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Content()
        }
    }
}
