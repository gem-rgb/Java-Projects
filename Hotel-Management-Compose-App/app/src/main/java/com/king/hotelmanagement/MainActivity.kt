package com.king.hotelmanagement

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.viewmodel.compose.viewModel
import com.king.hotelmanagement.ui.HotelApp
import com.king.hotelmanagement.ui.HotelTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HotelTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val hotelViewModel: HotelViewModel = viewModel()
                    HotelApp(hotelViewModel)
                }
            }
        }
    }
}