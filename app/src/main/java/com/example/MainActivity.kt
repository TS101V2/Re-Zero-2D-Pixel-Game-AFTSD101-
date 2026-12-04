package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.game.engine.GameEngine
import com.example.game.ui.ReZeroAppRoot
import com.example.ui.theme.ReZeroTheme

class MainActivity : ComponentActivity() {
    private val gameEngine: GameEngine by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReZeroTheme {
                ReZeroAppRoot(engine = gameEngine)
            }
        }
    }
}
