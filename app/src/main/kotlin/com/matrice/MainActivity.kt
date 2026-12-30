package com.matrice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.matrice.ui.scanner.ScannerScreen
import com.matrice.ui.theme.MatriceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MatriceTheme {
                ScannerScreen()
            }
        }
    }
}
