package com.afrocuisto.app.ui.screens.auth

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.afroReadableAccent

/** Tells why Kokot signed out by itself, and what to do if someone else opened the account. */
@Composable
fun ReplacedSessionDialog(device: String, onDismiss: () -> Unit) {
    val opened = if (device.isBlank()) {
        tr(
            "Votre compte vient d'être ouvert sur un autre appareil.",
            "Your account has just been opened on another device.",
            "Tu cuenta se acaba de abrir en otro dispositivo."
        )
    } else {
        tr(
            "Votre compte vient d'être ouvert sur un autre appareil ($device).",
            "Your account has just been opened on another device ($device).",
            "Tu cuenta se acaba de abrir en otro dispositivo ($device)."
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_solar_smartphone_linear),
                contentDescription = null,
                tint = afroReadableAccent(),
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                tr("Vous avez été déconnecté", "You have been signed out", "Se ha cerrado tu sesión"),
                fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                opened + " " + tr(
                    "Kokot ne reste ouvert que sur un seul appareil à la fois.\n\nCe n'était pas vous ? Changez vite votre mot de passe avec « Mot de passe oublié ? ».",
                    "Kokot stays open on one device at a time.\n\nWasn't it you? Change your password now with “Mot de passe oublié ?”.",
                    "Kokot solo permanece abierto en un dispositivo a la vez.\n\n¿No fuiste tú? Cambia ya tu contraseña con «Mot de passe oublié ?»."
                ),
                fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("J'ai compris", "Got it", "Entendido"), color = afroReadableAccent(), fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}
