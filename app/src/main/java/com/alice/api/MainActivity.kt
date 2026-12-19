package com.alice.api

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.alice.api.adb.AdbConnectionManager
import com.alice.api.adb.AdbConnectionState
import com.alice.api.pairing.hasNotificationPermission
import com.alice.api.pairing.openWirelessDebuggingSettings
import com.alice.api.pairing.showPairingCodeNotification
import com.alice.api.ui.theme.ActiveGreen
import com.alice.api.ui.theme.AliceTheme
import com.alice.api.ui.theme.Beige
import com.alice.api.ui.theme.Brown
import com.alice.api.ui.theme.BrownSoft
import com.alice.api.ui.theme.ErrorRed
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

private enum class AppDestination { Home, Pairing }

/** Pantalla completa: la navegación, el contenido y encima la animación de apertura. */
@Composable
private fun AppScreen() {
    var destination by remember { mutableStateOf(AppDestination.Home) }
    val context = LocalContext.current
    val connection = remember { AdbConnectionManager(context) }

    // La conexión vive mientras la app esté en pantalla, no solo en Home.
    DisposableEffect(Unit) {
        onDispose { connection.disconnect() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = destination,
            transitionSpec = {
                if (targetState == AppDestination.Pairing) {
                    (fadeIn(tween(300)) + slideInHorizontally(tween(350)) { it / 5 })
                        .togetherWith(
                            fadeOut(tween(180)) + slideOutHorizontally(tween(300)) { -it / 5 }
                        )
                } else {
                    (fadeIn(tween(300)) + slideInHorizontally(tween(350)) { -it / 5 })
                        .togetherWith(
                            fadeOut(tween(180)) + slideOutHorizontally(tween(300)) { it / 5 }
                        )
                }
            },
            label = "appNavigation"
        ) { target ->
            when (target) {
                AppDestination.Home -> ScreenContent(
                    connection = connection,
                    onPair = { destination = AppDestination.Pairing }
                )
                AppDestination.Pairing -> PairingScreen(
                    onBack = { destination = AppDestination.Home }
                )
            }
        }
        OpeningSunAnimation()
    }
}

/** Barras opacas arriba y abajo (color sólido) con el contenido entre ambas. */
@Composable
private fun ScreenContent(
    connection: AdbConnectionManager,
    onPair: () -> Unit
) {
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
            HomeScreen(connection = connection, onPair = onPair)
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
 * Pantalla de emparejamiento:
 * - Concede el permiso de notificaciones.
 * - Al concederlo, ese botón se transforma en el acceso a depuración inalámbrica.
 * - Queda una notificación esperando el código de emparejamiento.
 */
@Composable
private fun PairingScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }

    BackHandler(onBack = onBack)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
        if (granted) showPairingCodeNotification(context)
    }

    // Si el permiso se concede desde Ajustes, se refleja al volver a la pantalla.
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = hasNotificationPermission(context)
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    // En cuanto hay permiso, la notificación queda esperando el código.
    LaunchedEffect(notificationsGranted) {
        if (notificationsGranted) showPairingCodeNotification(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GoldLight, Gold)))
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .background(GoldDeep)
                .windowInsetsTopHeight(WindowInsets.systemBars)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GoldDeep)
                .padding(start = 4.dp, end = 20.dp, top = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = "Volver",
                    tint = Brown,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(
                    text = "Emparejar",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Brown,
                        fontSize = 24.sp,
                        letterSpacing = (-0.5).sp
                    )
                )
                Text(
                    text = "Depuración inalámbrica",
                    color = Brown.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        .padding(18.dp)
                        .animateContentSize()
                ) {
                    Text(
                        text = "Permisos y emparejamiento",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Brown
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Alice necesita permiso de notificaciones para mostrarte el campo donde ingresarás el código de emparejamiento.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrownSoft,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Crossfade(
                        targetState = notificationsGranted,
                        animationSpec = tween(350),
                        label = "notificationPermission"
                    ) { granted ->
                        if (granted) {
                            OutlinedButton(
                                onClick = { openWirelessDebuggingSettings(context) },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                border = BorderStroke(1.5.dp, BrownSoft.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Brown)
                            ) {
                                ActionButtonContent(
                                    text = "Abrir depuración inalámbrica",
                                    iconRes = R.drawable.ic_settings
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldDeep,
                                    contentColor = Brown
                                )
                            ) {
                                ActionButtonContent(
                                    text = "Conceder permiso de notificaciones",
                                    iconRes = R.drawable.ic_clouds
                                )
                            }
                        }
                    }
                }
            }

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
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Cómo emparejar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Brown
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "1. Concede las notificaciones.\n" +
                            "2. Abre depuración inalámbrica y activa «Emparejar dispositivo con código».\n" +
                            "3. Toca «Emparejar con código» en la notificación e ingresa el código de 6 dígitos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrownSoft,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .background(GoldDeep)
                .windowInsetsBottomHeight(WindowInsets.systemBars)
        )
    }
}

/**
 * Pantalla principal con las tarjetas a todo el ancho:
 * - Tarjeta 1: estado de la conexión ADB (Sol o Nube) con el texto descriptivo.
 * - Tarjeta 2: iniciar/detener la conexión de la app.
 * - Tarjeta 3: conexión directa o asistida por PC.
 * - Tarjeta 4: información de la app.
 */
@Composable
private fun HomeScreen(
    connection: AdbConnectionManager,
    onPair: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val state = connection.state

    val isConnected = state is AdbConnectionState.Connected
    val isBusy = state is AdbConnectionState.Scanning

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Tarjeta 1: Estado de la conexión
        Card1ServiceStatus(state = state)

        Card2ServiceControls(
            isServiceActive = isConnected,
            isBusy = isBusy,
            onStartService = { scope.launch { connection.connect() } },
            onStopService = { connection.disconnect() }
        )

        Card3ConnectionControls(
            onPair = onPair,
            onStartDirectly = { scope.launch { connection.connect() } }
        )

        AboutCard()
    }
}

/**
 * Tarjeta 1:
 * - Parte izquierda: Sol brillando (conectado) o Nube (inactivo) dentro de un círculo.
 * - Texto a la derecha: estado, descripción y puerto de la conexión.
 * Es solo informativa: las acciones están en las tarjetas 2 y 3.
 */
@Composable
private fun Card1ServiceStatus(state: AdbConnectionState) {
    val isServiceActive = state is AdbConnectionState.Connected
    val isScanning = state is AdbConnectionState.Scanning

    val statusColor by animateColorAsState(
        targetValue = when {
            isServiceActive -> ActiveGreen
            isScanning -> GoldDeep
            state is AdbConnectionState.Error -> ErrorRed
            else -> InactiveGray
        },
        animationSpec = tween(400),
        label = "statusColor"
    )
    val iconBackground by animateColorAsState(
        targetValue = if (isServiceActive) {
            Gold.copy(alpha = 0.28f)
        } else {
            BrownSoft.copy(alpha = 0.10f)
        },
        animationSpec = tween(400),
        label = "iconBackground"
    )
    val statusLabel = when (state) {
        is AdbConnectionState.Connected -> "SERVICIO ACTIVO"
        is AdbConnectionState.Scanning -> "CONECTANDO"
        is AdbConnectionState.Error -> "ERROR DE CONEXIÓN"
        is AdbConnectionState.NotFound, is AdbConnectionState.Disconnected ->
            "SERVICIO INACTIVO"
    }
    val statusText = when (state) {
        is AdbConnectionState.Connected -> "Alice Service Is Running As Shell"
        is AdbConnectionState.Scanning -> "Buscando conexión ADB..."
        is AdbConnectionState.Error -> "No se pudo autenticar ADB"
        is AdbConnectionState.NotFound, is AdbConnectionState.Disconnected ->
            "Service Is Inactive"
    }
    val hintText = when (state) {
        is AdbConnectionState.Connected -> "Puerto ${state.port}"
        is AdbConnectionState.Scanning -> "Probando 5555 y 5554 · Autoriza si aparece el diálogo"
        is AdbConnectionState.Error -> state.message
        is AdbConnectionState.NotFound -> "Sin ADB en 5555 ni 5554"
        is AdbConnectionState.Disconnected -> "Sin conexión"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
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
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = isServiceActive,
                    animationSpec = tween(400),
                    label = "serviceIcon"
                ) { active ->
                    Image(
                        painter = painterResource(
                            id = if (active) R.drawable.sun else R.drawable.clouds_real
                        ),
                        contentDescription = if (active) "Sol brillando" else "Nube",
                        modifier = Modifier.size(46.dp)
                    )
                }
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
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Crossfade(
                    targetState = statusText,
                    animationSpec = tween(300),
                    label = "statusText"
                ) { text ->
                    Text(
                        text = text,
                        color = Brown,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Crossfade(
                    targetState = hintText,
                    animationSpec = tween(300),
                    label = "hintText"
                ) { text ->
                    Text(
                        text = text,
                        color = BrownSoft,
                        fontSize = 12.sp
                    )
                }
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
    isBusy: Boolean,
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
                enabled = !isServiceActive && !isBusy,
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
                enabled = isServiceActive || isBusy,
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
private fun Card3ConnectionControls(
    onPair: () -> Unit,
    onStartDirectly: () -> Unit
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
            OutlinedButton(
                onClick = onPair,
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
                onClick = onStartDirectly,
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

/** Tarjeta 4: información de la aplicación. */
@Composable
private fun AboutCard() {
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
                .padding(18.dp)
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
                        painter = painterResource(id = R.drawable.ic_sun_glowing),
                        contentDescription = null,
                        tint = GoldDeep,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Acerca de",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Brown
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Alice es un asistente del sistema que administra el servicio local y la conexión ADB del dispositivo.",
                style = MaterialTheme.typography.bodyMedium,
                color = BrownSoft,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Versión 1.0",
                color = BrownSoft,
                fontSize = 12.sp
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
        val context = LocalContext.current
        val connection = remember { AdbConnectionManager(context) }
        ScreenContent(connection = connection, onPair = {})
    }
}
