package com.example.finman.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.finman.FinmanApplication
import com.example.finman.presentation.home.HomeScreen
import com.example.finman.presentation.theme.FinmanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as FinmanApplication).container
        setContent {
            FinmanTheme {
                HomeScreen(container)
            }
        }
    }
}
