package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.MizaniyatiDatabase
import com.example.data.local.ThemePreferences
import com.example.data.repository.MizaniyatiRepository
import com.example.ui.MizaniyatiApp
import com.example.ui.MizaniyatiViewModel
import com.example.ui.MizaniyatiViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = MizaniyatiDatabase.getInstance(applicationContext)
        val themePrefs = ThemePreferences(applicationContext)
        val repository = MizaniyatiRepository(db, themePrefs)
        val viewModel = ViewModelProvider(
            this,
            MizaniyatiViewModelFactory(repository)
        )[MizaniyatiViewModel::class.java]

        setContent {
            MizaniyatiApp(viewModel = viewModel)
        }
    }
}
