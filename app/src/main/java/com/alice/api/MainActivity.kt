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
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.font.FontWeight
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
    var isServiceActive by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Barra del sistema (Status bar inset)
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .background(GoldDeep)
                .windowInsetsTopHeight(WindowInsets.systemBars)
        )

        // Barra superior con icono y estado del servicio
        ServiceHeaderBar(
            isServiceActive = isServiceActive,
            onToggleState = { isServiceActive = !isServiceActive }
        )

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
 * Barra superior (de hasta arriba, centrada en la parte izquierda):
 * Muestra el icono (sol brillando o nubes) y el texto correspondiente con soporte HTML.
 * Al pulsar en la barra se conmuta el estado para previsualizar ambos modos.
 */
@Composable
private fun ServiceHeaderBar(
    isServiceActive: Boolean,
    onToggleState: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(GoldDeep)
            .clickable { onToggleState() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icono a la izquierda: Sol brillando (activo) o Nubes (inactivo)
        Image(
            painter = painterResource(
                id = if (isServiceActive) R.drawable.sun else R.drawable.ic_clouds
            ),
            contentDescription = if (isServiceActive) "Sol brillando" else "Nubes",
            modifier = Modifier.size(36.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Texto a la derecha, posicionado levemente hacia abajo (semi abajo)
        Column(
            modifier = Modifier
                .padding(top = 4.dp),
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
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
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

/**
 * Pantalla principal: cuatro cards a todo el ancho, apiladas de arriba abajo.
 * La primera es corta; la segunda mide el doble; la tercera es la más larga;
 * y la cuarta es como la primera.
 */
@Composable
private fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AliceCard(
            height = 100.dp,
            title = "Tarjeta 1",
            description = "Descripción breve de la primera tarjeta."
        )
        AliceCard(
            height = 200.dp,
            title = "Tarjeta 2",
            description = "Descripción breve de la segunda tarjeta."
        )
        AliceCard(
            height = 300.dp,
            title = "Tarjeta 3",
            description = "Descripción breve de la tercera tarjeta."
        )
        AliceCard(
            height = 100.dp,
            title = "Tarjeta 4",
            description = "Descripción breve de la cuarta tarjeta."
        )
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

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    AliceTheme {
        ScreenContent()
    }
}
