package com.alice.api

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.alice.api.ui.theme.AliceTheme
import com.alice.api.ui.theme.Brown
import com.alice.api.ui.theme.BrownSoft
import com.alice.api.ui.theme.Gold
import com.alice.api.ui.theme.GoldDeep
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupWindow()
        setContent {
            AliceTheme {
                AppScreen()
            }
        }
    }

    /**
     * La ventana se extiende bajo las barras del sistema (edge-to-edge). Como Android 15+
     * ignora los colores de esas barras, la app pinta las zonas ella misma con color sólido.
     */
    private fun setupWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Solo tienen efecto en versiones anteriores a Android 15
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.parseColor("#E8740A")
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.parseColor("#E8740A")

        // Iconos oscuros sobre el dorado
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        // Sin la barra de contraste gris bajo la barra de navegación
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }
}

/** Pantalla completa: el contenido y, encima, la animación de apertura. */
@Composable
private fun AppScreen() {
    Box(modifier = Modifier.fillMaxSize()) {
        ScreenContent()
        OpeningSunAnimation()
    }
}

/** Barras opacas arriba y abajo (color sólido) con el contenido entre ambas. */
@Composable
private fun ScreenContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Barra de estado del sistema (Status bar inset)
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .background(GoldDeep)
                .windowInsetsTopHeight(WindowInsets.systemBars)
        )

        // Barra superior: Nombre de la App ("Alice") a la izquierda y Engranaje de Configuración a la derecha
        TopHeaderBar()

        Box(modifier = Modifier.weight(1f)) {
            HomeScreen()
        }

        // Barra inferior del sistema (Navigation bar inset)
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .background(GoldDeep)
                .windowInsetsBottomHeight(WindowInsets.systemBars)
        )
    }
}

/**
 * Barra superior de la aplicación:
 * - Parte izquierda: Nombre de la app ("Alice")
 * - Parte derecha: Ícono de engranaje de configuración
 */
@Composable
private fun TopHeaderBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(GoldDeep)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Alice",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = Brown,
                fontSize = 22.sp
            )
        )

        IconButton(onClick = { /* Abrir configuración */ }) {
            Icon(
                painter = painterResource(id = R.drawable.ic_settings),
                contentDescription = "Configuración",
                tint = Brown,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

/**
 * Pantalla principal con cuatro tarjetas a todo el ancho:
 * - Tarjeta 1: Contiene el estado del servicio (Sol o Nube realista) y el texto descriptivo
 *   que abarca desde el ícono hasta el final de la tarjeta.
 * - Tarjeta 2, 3 y 4: Tarjetas siguientes con diferentes alturas.
 */
@Composable
private fun HomeScreen() {
    var isServiceActive by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Tarjeta 1: Estado del servicio
        Card1ServiceStatus(
            isServiceActive = isServiceActive,
            onToggleState = { isServiceActive = !isServiceActive }
        )

        // Tarjeta 2
        AliceCard(
            height = 200.dp,
            title = "Tarjeta 2",
            description = "Descripción breve de la segunda tarjeta."
        )

        // Tarjeta 3
        AliceCard(
            height = 300.dp,
            title = "Tarjeta 3",
            description = "Descripción breve de la tercera tarjeta."
        )

        // Tarjeta 4
        AliceCard(
            height = 100.dp,
            title = "Tarjeta 4",
            description = "Descripción breve de la cuarta tarjeta."
        )
    }
}

/**
 * Tarjeta 1:
 * - Parte izquierda: Sol brillando (activo) o Nube realista (inactivo).
 * - Texto a la derecha: Abarca desde el ícono hasta el final de la tarjeta.
 * Al tocar la tarjeta se conmuta entre estado activo e inactivo.
 */
@Composable
private fun Card1ServiceStatus(
    isServiceActive: Boolean,
    onToggleState: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(115.dp)
            .clickable { onToggleState() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ícono a la izquierda: Sol o Nube realista
            Image(
                painter = painterResource(
                    id = if (isServiceActive) R.drawable.sun else R.drawable.clouds_real
                ),
                contentDescription = if (isServiceActive) "Sol brillando" else "Nube realista",
                modifier = Modifier.size(52.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            // Texto a la derecha que abarca el resto de la tarjeta
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                val htmlText = if (isServiceActive) {
                    "<b>Alice Service</b> Is Running As <i>Shell</i>"
                } else {
                    "<b>Service</b> Is <i>Inactive</i>"
                }

                Text(
                    text = AnnotatedString.fromHtml(htmlText),
                    color = Brown,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun AliceCard(
    height: Dp,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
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

/** Animación de apertura: el sol gira sobre sí mismo y se funde con la pantalla. */
@Composable
private fun OpeningSunAnimation() {
    var finished by remember { mutableStateOf(false) }
    val rotation = remember { Animatable(0f) }
    val scale = remember { Animatable(0.5f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        }
        // Dos vueltas completas sobre su propio eje
        rotation.animateTo(720f, tween(1500, easing = LinearOutSlowInEasing))
        overlayAlpha.animateTo(0f, tween(450))
        finished = true
    }

    if (!finished) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Gold)
                .alpha(overlayAlpha.value),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.sun),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(220.dp)
                    .graphicsLayer {
                        rotationZ = rotation.value
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    AliceTheme {
        ScreenContent()
    }
}
