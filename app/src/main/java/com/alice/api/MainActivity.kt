package com.alice.api

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.alice.api.ui.theme.AliceTheme
import com.alice.api.ui.theme.BrownSoft

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()
        setContent {
            AliceTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HomeScreen()
                }
            }
        }
    }

    /**
     * Edge-to-edge: el contenido se dibuja detrás de las barras del sistema,
     * que quedan transparentes. Los insets se aplican en la propia UI (systemBarsPadding).
     */
    private fun setupEdgeToEdge() {
        WindowCompat.setDecorFitsSystemWindows(window, false)

        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        // Iconos oscuros sobre el fondo dorado
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true

        // Sin la barra de contraste gris bajo la barra de navegación
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }
}

/**
 * Pantalla principal: cuatro cards apiladas de arriba abajo.
 * La primera y la última son estrechas; la segunda mide el doble y la tercera es la más ancha.
 */
@Composable
private fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AliceCard(
            widthFraction = 0.4f,
            height = 180.dp,
            title = "Tarjeta 1",
            description = "Descripción breve de la primera tarjeta."
        )
        AliceCard(
            widthFraction = 0.8f,
            height = 170.dp,
            title = "Tarjeta 2",
            description = "Descripción breve de la segunda tarjeta."
        )
        AliceCard(
            widthFraction = 1f,
            height = 160.dp,
            title = "Tarjeta 3",
            description = "Descripción breve de la tercera tarjeta."
        )
        AliceCard(
            widthFraction = 0.4f,
            height = 180.dp,
            title = "Tarjeta 4",
            description = "Descripción breve de la cuarta tarjeta."
        )
    }
}

@Composable
private fun AliceCard(
    widthFraction: Float,
    height: Dp,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(height),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = BrownSoft
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    AliceTheme {
        HomeScreen()
    }
}
