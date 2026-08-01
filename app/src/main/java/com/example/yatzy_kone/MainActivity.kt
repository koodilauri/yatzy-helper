package com.example.yatzy_kone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.yatzy_kone.ui.YatzyScreen
import com.example.yatzy_kone.ui.YatzyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YatzyTheme {
                YatzyScreen()
            }
        }
    }
}
