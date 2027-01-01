package com.nautaflow.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nautaflow.app.data.AppStore
import com.nautaflow.app.service.TimerService
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NautaFlowApp() }
    }
}

private enum class Destination(val label: String) { HOME("Inicio"), PLANS("Planes"), NAUTA("Nauta") }

@Composable
private fun NautaFlowApp() {
    val context = LocalContext.current
    val store = remember { AppStore(context) }
    var destination by remember { mutableStateOf(Destination.HOME) }
    var dark by remember { mutableStateOf(true) }
    val colors = if (Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) darkColorScheme() else lightColorScheme()

    MaterialTheme(colorScheme = colors) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    Destination.entries.forEach { item ->
                        val icon = when (item) { Destination.HOME -> Icons.Default.Home; Destination.PLANS -> Icons.Default.ShoppingCart; Destination.NAUTA -> Icons.Default.Wifi }
                        NavigationBarItem(selected = destination == item, onClick = { destination = item }, icon = { Icon(icon, null) }, label = { Text(item.label) })
                    }
                }
            }
        ) { padding ->
            when (destination) {
                Destination.HOME -> HomeScreen(Modifier.padding(padding), store, onPlans = { destination = Destination.PLANS }, onNauta = { destination = Destination.NAUTA }, dark = dark, onTheme = { dark = !dark })
                Destination.PLANS -> PlansScreen(Modifier.padding(padding))
                Destination.NAUTA -> NautaScreen(Modifier.padding(padding), store)
            }
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier, store: AppStore, onPlans: () -> Unit, onNauta: () -> Unit, dark: Boolean, onTheme: () -> Unit) {
    val context = LocalContext.current
    val timerRepository = remember { (context.applicationContext as NautaFlowApplication).timerRepository }
    val timerState by timerRepository.state.collectAsState()
    var showTimer by remember { mutableStateOf(false) }
    val overlayLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(timerState.isRunning) {
        if (timerState.isRunning) TimerService.resume(context)
        while (timerState.isRunning) {
            timerRepository.refresh()
            delay(1000)
        }
    }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("NAUTAFLOW", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text("Tu conexión, bajo control.", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onTheme) { Icon(Icons.Default.Contrast, "Cambiar tema") }
            }
        }
        item {
            Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CENTRO DE CONTROL", style = MaterialTheme.typography.labelMedium)
                    Text(if (timerState.isRunning) "Temporizador activo" else "Todo listo para conectar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(if (timerState.isRunning) formatTime(timerState.remainingSeconds) else "Administra tu sesión Nauta desde un solo lugar.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    if (timerState.isRunning) Text("Conteo local iniciado manualmente", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Text("Accesos rápidos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickCard("Planes y paquetes", Icons.Default.ShoppingBag, Modifier.weight(1f), onPlans)
                QuickCard("Nauta Internet", Icons.Default.Wifi, Modifier.weight(1f), onNauta)
            }
        }
        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Timer, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Burbuja de tiempo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("Inicia un conteo y mantenlo visible sobre otras aplicaciones. Necesita permiso para mostrarse encima de otras apps.", style = MaterialTheme.typography.bodyMedium)
                    if (timerState.isRunning) {
                        Text(formatTime(timerState.remainingSeconds), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { TimerService.stop(context) }) { Icon(Icons.Default.Stop, null); Spacer(Modifier.width(8.dp)); Text("Detener") }
                    } else {
                        Button(onClick = { showTimer = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("Iniciar temporizador") }
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Actividad reciente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val history = store.history().take(3)
                    if (history.isEmpty()) Text("Aquí aparecerán tus sesiones registradas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    history.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        item {
            TextButton(onClick = {
                if (Build.VERSION.SDK_INT >= 26 && !Settings.canDrawOverlays(context)) {
                    overlayLauncher.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                } else if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }) { Icon(Icons.Default.Tune, null); Spacer(Modifier.width(8.dp)); Text("Permisos de burbuja y notificaciones") }
            TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }) { Icon(Icons.Default.BatterySaver, null); Spacer(Modifier.width(8.dp)); Text("Revisar optimización de batería") }
        }
    }
    if (timerState.recoveryUncertain) {
        AlertDialog(
            onDismissRequest = { timerRepository.stop() },
            title = { Text("Revisar temporizador") },
            text = { Text("El dispositivo se reinició. Android no permite verificar con exactitud el tiempo transcurrido si el reloj pudo cambiar durante el apagado. El temporizador anterior se ha detenido para evitar mostrar un tiempo incorrecto.") },
            confirmButton = { TextButton(onClick = { timerRepository.stop() }) { Text("Entendido") } }
        )
    }
    if (showTimer) {
        var minutes by remember { mutableStateOf("270") }
        AlertDialog(
            onDismissRequest = { showTimer = false },
            title = { Text("Configurar temporizador") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Duración en minutos. Por ejemplo, 270 = 4 h 30 min.")
                    OutlinedTextField(value = minutes, onValueChange = { minutes = it.filter(Char::isDigit).take(4) }, label = { Text("Minutos") }, singleLine = true)
                    Text("La burbuja será visible en cualquier aplicación si autorizas la superposición.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = {
                val mins = minutes.toLongOrNull()?.coerceIn(1, 1440) ?: 270L
                if (Build.VERSION.SDK_INT >= 26 && !Settings.canDrawOverlays(context)) {
                    overlayLauncher.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                    return@TextButton
                }
                if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                TimerService.start(context, mins * 60)
                store.addHistory("Temporizador iniciado · ${SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())} · $mins min")
                showTimer = false
            }) { Text("Iniciar") } },
            dismissButton = { TextButton(onClick = { showTimer = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun QuickCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier.height(126.dp), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

private data class Plan(val group: String, val name: String, val price: String, val note: String = "")

@Composable
private fun PlansScreen(modifier: Modifier) {
    val plans = listOf(
        Plan("Paquetes combinados", "2 GB + 15 MIN + 20 SMS", "120 CUP", "+ 300 MB CU"),
        Plan("Paquetes combinados", "4 GB + 35 MIN + 40 SMS", "240 CUP", "+ 300 MB CU"),
        Plan("Paquetes combinados", "6 GB + 60 MIN + 70 SMS", "360 CUP", "+ 300 MB CU"),
        Plan("Datos todas las redes", "Bolsa diaria 200 MB", "25 CUP", "+ 300 MB CU"),
        Plan("Datos todas las redes", "4.5 GB", "240 CUP", "+ 300 MB CU"),
        Plan("Plan Voz", "5 minutos", "37.50 CUP"), Plan("Plan Voz", "10 minutos", "72.50 CUP"),
        Plan("Plan Voz", "15 minutos", "105 CUP"), Plan("Plan Voz", "25 minutos", "162.50 CUP"), Plan("Plan Voz", "40 minutos", "250 CUP")
    )
    var selected by remember { mutableStateOf("") }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Planes y paquetes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Text("Catálogo de referencia · precios sujetos a cambios de ETECSA.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        plans.groupBy { it.group }.forEach { (group, groupPlans) ->
            item { Text(group, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            items(groupPlans) { plan ->
                Card(onClick = { selected = plan.name }, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = if (selected == plan.name) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected == plan.name, onClick = { selected = plan.name })
                        Column(Modifier.weight(1f)) { Text(plan.name, fontWeight = FontWeight.Medium); if (plan.note.isNotBlank()) Text(plan.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text(plan.price, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { Text("La selección es informativa. La compra real aún no está conectada a ETECSA.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun NautaScreen(modifier: Modifier, store: AppStore) {
    val context = LocalContext.current
    var accounts by remember { mutableStateOf(store.accounts()) }
    var account by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Nauta Internet", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Wifi, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                    Text("Conéctate a Nauta", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("NautaFlow no almacena contraseñas ni suplanta el portal de ETECSA. Abre el portal oficial en el navegador para iniciar o cerrar sesión.")
                    Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://secure.etecsa.net:8443/"))) }, modifier = Modifier.fillMaxWidth()) { Text("Abrir portal Nauta") }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mis cuentas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, null); Text("Añadir") }
            }
            Text("Se guardan únicamente los nombres de usuario en este dispositivo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (accounts.isEmpty()) item { Text("Todavía no has guardado cuentas.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(accounts) { user ->
            Card(shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccountCircle, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp)); Text(user, Modifier.weight(1f))
                    IconButton(onClick = { store.removeAccount(user); accounts = store.accounts() }) { Icon(Icons.Default.DeleteOutline, "Eliminar") }
                }
            }
        }
        item { Text("El tiempo que muestra el temporizador es un conteo local. No se lee automáticamente el saldo de tiempo del servidor Nauta.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    if (showAdd) AlertDialog(
        onDismissRequest = { showAdd = false }, title = { Text("Añadir cuenta Nauta") },
        text = { OutlinedTextField(account, { account = it }, label = { Text("Usuario / correo") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { store.addAccount(account); accounts = store.accounts(); account = ""; showAdd = false }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancelar") } }
    )
}

private fun formatTime(seconds: Long): String = String.format(Locale.getDefault(), "%02d:%02d:%02d", seconds / 3600, (seconds % 3600) / 60, seconds % 60)
