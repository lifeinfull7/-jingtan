package com.vaultgram.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vaultgram.app.ui.VaultGramAppRoot
import com.vaultgram.app.ui.VaultViewModel
import com.vaultgram.app.ui.theme.VaultGramTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: VaultViewModel = viewModel()
            val isWarmTheme by vm.isWarmTheme.collectAsState()
            VaultGramTheme(isWarmTheme = isWarmTheme) {
                VaultGramAppRoot(viewModel = vm)
            }
        }
    }
}
