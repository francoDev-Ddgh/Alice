package com.alice.api

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.alice.api.ui.theme.ActiveGreen
import com.alice.api.ui.theme.AliceTheme
import com.alice.api.ui.theme.Beige
import com.alice.api.ui.theme.Brown
import com.alice.api.ui.theme.BrownSoft
import com.alice.api.ui.theme.Gold
import com.alice.api.ui.theme.GoldDeep
import com.alice.api.ui.theme.GoldLight
import com.alice.api.ui.theme.InactiveGray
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
            .background(Brush.verticalGradient(listOf(GoldLight, Gold)))
    ) {
        // Barra de estado del sistema (Status bar inset)
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .background(GoldDeep)
                .windowInsetsTopHeight(WindowInsets.systemBars)
        )

        // Barra superior: nombre de la app a la izquierda y engranaje a la derecha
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
 * - Parte izquierda: nombre de la app y un subtítulo.
 * - Parte derecha: botón circular con el ícono de configuración.
 */
@Composable
private fun TopHeaderBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(GoldDeep)
            .padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Alice",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = Brown,
                    fontSize = 24.sp,
                    letterSpacing = (-0.5).sp
                )
            )
            Text(
                text = "Asistente del sistema",
                color = Brown.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
        }

        IconButton(
            onClick = { /* Abrir configuración */ },
            modifier = Modifier.background(Beige.copy(alpha = 0.5f), CircleShape)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_settings),
                contentDescription = "Configuración",
                tint = Brown,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Pantalla principal con las tarjetas a todo el ancho:
 * - Tarjeta 1: estado del servicio (Sol o Nube) con el texto descriptivo.
 * - Tarjetas siguientes: secciones de la app con ícono, título y descripción.
 */
@Composable
private fun HomeScreen() {
    var isServiceActive by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Tarjeta 1: Estado del servicio
        Card1ServiceStatus(
            isServiceActive = isServiceActive,
            onToggleState = { isServiceActive = !isServiceActive }
        )

        Card2ServiceControls(
            isServiceActive = isServiceActive,
            onStartService = { isServiceActive = true },
            onStopService = { isServiceActive = false }
        )

        Card3ConnectionControls()

        AliceCard(
            height = 120.dp,
            iconRes = R.drawable.ic_settings,
            title = "Preferencias",
            description = "Personaliza el comportamiento del servicio."
        )
    }
}

/**
 * Tarjeta 1:
 * - Parte izquierda: Sol brillando (activo) o Nube (inactivo) dentro de un círculo.
 * - Texto a la derecha: estado, descripción y pista de acción.
 * Al tocar la tarjeta se conmuta entre estado activo e inactivo.
 */
@Composable
private fun Card1ServiceStatus(
    isServiceActive: Boolean,
    onToggleState: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(150),
        label = "pressScale"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isServiceActive) 1f else 0.9f,
        animationSpec = tween(350),
        label = "iconScale"
    )
    val statusColor = if (isServiceActive) ActiveGreen else InactiveGray

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onToggleState
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        if (isServiceActive) Gold.copy(alpha = 0.28f)
                        else BrownSoft.copy(alpha = 0.10f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(
                        id = if (isServiceActive) R.drawable.sun else R.drawable.clouds_real
                    ),
                    contentDescription = if (isServiceActive) "Sol brillando" else "Nube",
                    modifier = Modifier
                        .size(46.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isServiceActive) "SERVICIO ACTIVO" else "SERVICIO INACTIVO",
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isServiceActive) {
                        "Alice Service Is Running As Shell"
                    } else {
                        "Service Is Inactive"
                    },
                    color = Brown,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Normal
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Toca para cambiar el estado",
                    color = BrownSoft,
                    fontSize = 12.sp
                )
            }
        }
    }
}

/**
 * Tarjeta 2: control del servicio con dos botones compactos alineados a la izquierda.
 * No lleva descripción, solo las acciones de iniciar y detener.
 */
@Composable
private fun Card2ServiceControls(
    isServiceActive: Boolean,
    onStartService: () -> Unit,
    onStopService: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onStartService,
                enabled = !isServiceActive,
                modifier = Modifier.height(42.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldDeep,
                    contentColor = Brown
                )
            ) {
                ActionButtonContent(
                    text = "Iniciar Servicio",
                    iconRes = R.drawable.ic_sun_glowing
                )
            }

            OutlinedButton(
                onClick = onStopService,
                enabled = isServiceActive,
                modifier = Modifier.height(42.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 18.dp),
                border = BorderStroke(1.5.dp, BrownSoft.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Brown)
            ) {
                ActionButtonContent(
                    text = "Detener Servicio",
                    iconRes = R.drawable.ic_clouds
                )
            }
        }
    }
}

/**
 * Tarjeta 3: opciones de conexión, con el mismo estilo de botones
 * compactos que la tarjeta 2.
 */
@Composable
private fun Card3ConnectionControls() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { /* Emparejar con la PC */ },
                modifier = Modifier.height(42.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 18.dp),
                border = BorderStroke(1.5.dp, BrownSoft.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Brown)
            ) {
                ActionButtonContent(
                    text = "Emparejar",
                    iconRes = R.drawable.ic_settings
                )
            }

            OutlinedButton(
                onClick = { /* Iniciar conectado a la PC */ },
                modifier = Modifier.height(42.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 18.dp),
                border = BorderStroke(1.5.dp, BrownSoft.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Brown)
            ) {
                ActionButtonContent(
                    text = "Iniciar Con Una PC",
                    iconRes = R.drawable.ic_clouds
                )
            }

            Button(
                onClick = { /* Iniciar sin PC */ },
                modifier = Modifier.height(42.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldDeep,
                    contentColor = Brown
                )
            ) {
                ActionButtonContent(
                    text = "Iniciar Directamente",
                    iconRes = R.drawable.ic_sun_glowing
                )
            }
        }
    }
}

/** Contenido común de los botones compactos: ícono + texto. */
@Composable
private fun RowScope.ActionButtonContent(text: String, iconRes: Int) {
    Icon(
        painter = painterResource(id = iconRes),
        contentDescription = null,
        modifier = Modifier.size(16.dp)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(text = text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun AliceCard(
    height: Dp,
    iconRes: Int,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Gold.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        tint = GoldDeep,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Brown
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = BrownSoft,
                lineHeight = 20.sp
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
