package com.example

import android.os.Bundle
import androidx.compose.runtime.Composable
import com.example.core.ai.configureAppCheck
import com.example.core.base.BaseActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : BaseActivity() {

    override fun onBeforeContent(savedInstanceState: Bundle?) {
        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)
    }

    @Composable
    override fun Content() {
        TricolourStudioApp()
    }
}
