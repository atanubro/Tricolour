package com.example

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Hilt Application entry point for Tricolour Art & Rangoli Studio.
 * Note: Firebase App Check is intentionally initialized in MainActivity.onCreate()
 * so launch Intent extras are captured reliably.
 */
@HiltAndroidApp
class TricolourStudioApplication : Application()
