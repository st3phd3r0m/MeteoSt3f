package com.example.meteost3f

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.meteost3f.ui.FavoritesScreen
import com.example.meteost3f.ui.FavoritesViewModel
import com.example.meteost3f.ui.WeatherScreen
import com.example.meteost3f.ui.WeatherViewModel
import com.example.meteost3f.ui.theme.MeteoSt3fTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MeteoSt3fTheme {
                val weatherViewModel: WeatherViewModel = viewModel()
                val favoritesViewModel: FavoritesViewModel = viewModel()
                val favorites by favoritesViewModel.favorites.collectAsStateWithLifecycle()
                var showFavorites by rememberSaveable { mutableStateOf(false) }

                BackHandler(enabled = showFavorites) { showFavorites = false }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val contentModifier = Modifier.padding(innerPadding)
                    if (showFavorites) {
                        FavoritesScreen(
                            viewModel = favoritesViewModel,
                            onBack = { showFavorites = false },
                            onFavoriteClick = {
                                weatherViewModel.showLocation(it)
                                showFavorites = false
                            },
                            modifier = contentModifier,
                        )
                    } else {
                        WeatherScreen(
                            favorites = favorites,
                            onManageFavorites = { showFavorites = true },
                            modifier = contentModifier,
                            viewModel = weatherViewModel,
                        )
                    }
                }
            }
        }
    }
}
