package com.lucirte.admin.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lucirte.admin.data.AppUpdater
import com.lucirte.admin.ui.theme.GlassCardShape
import com.lucirte.admin.ui.theme.InkEspresso
import com.lucirte.admin.ui.theme.PetalSurfaceVariant
import com.lucirte.admin.ui.theme.PillShape
import com.lucirte.admin.ui.theme.RosewoodPrimary
import com.lucirte.admin.ui.theme.SoftInkPlum
import kotlinx.coroutines.launch

/** Al abrir la app busca una versión nueva y, si hay, ofrece descargarla e instalarla. */
@Composable
fun UpdateChecker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<AppUpdater.Update?>(null) }
    var progress by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(Unit) { update = AppUpdater.check() }

    val available = update ?: return
    val downloading = progress != null

    AlertDialog(
        onDismissRequest = { if (!downloading) update = null },
        title = { Text("Nueva versión ${available.versionName}", fontWeight = FontWeight.Bold, color = InkEspresso) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(available.notes.ifBlank { "Hay una actualización disponible." }, color = SoftInkPlum)
                progress?.let {
                    LinearProgressIndicator(
                        progress = { it },
                        color = RosewoodPrimary,
                        trackColor = PetalSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Descargando… ${(it * 100).toInt()}%", color = SoftInkPlum)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !downloading,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(containerColor = RosewoodPrimary, contentColor = Color.White),
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                        Toast.makeText(context, "Activá \"Permitir de esta fuente\" y volvé a tocar Actualizar", Toast.LENGTH_LONG).show()
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                        )
                        return@Button
                    }
                    scope.launch {
                        progress = 0f
                        try {
                            val apk = AppUpdater.download(context, available) { progress = it }
                            AppUpdater.install(context, apk) { msg ->
                                Toast.makeText(context, "No se pudo actualizar: $msg", Toast.LENGTH_LONG).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, "No se pudo descargar: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                        progress = null
                    }
                }
            ) { Text("Actualizar", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(enabled = !downloading, onClick = { update = null }) {
                Text("Más tarde", color = RosewoodPrimary)
            }
        },
        containerColor = Color.White,
        shape = GlassCardShape
    )
}
