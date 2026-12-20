package com.raphael.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.raphael.assistant.ui.RaphaelViewModel
import com.raphael.assistant.ui.navigation.RaphaelNav
import com.raphael.assistant.ui.theme.RaphaelBlack
import com.raphael.assistant.ui.theme.RaphaelTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RaphaelTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = RaphaelBlack) {
                    val vm: RaphaelViewModel = viewModel()
                    RaphaelNav(vm = vm)
                }
            }
        }
    }
}
