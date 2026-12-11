package com.duoc.notixnuevo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.duoc.notixnuevo.ui.PantallaNotix
import com.duoc.notixnuevo.ui.TemaNotix
import com.duoc.notixnuevo.viewmodel.NotixViewModel

class MainActivity : ComponentActivity() {
    private val vm: NotixViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            TemaNotix {
                PantallaNotix(vm)
            }
        }
    }
}
