package com.duoc.notixnuevo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val TintaNotix = Color(0xFF12332D)
internal val VerdeNotix = Color(0xFF0F5148)
internal val FondoNotix = Color(0xFFF0F5F2)
internal val AlertaNotix = Color(0xFF815208)
internal val FondoAlerta = Color(0xFFFFEFCE)

private val esquema = lightColorScheme(
    primary = VerdeNotix,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEFE4),
    onPrimaryContainer = TintaNotix,
    secondaryContainer = Color(0xFFE3EFE8),
    onSecondaryContainer = TintaNotix,
    background = FondoNotix,
    onBackground = TintaNotix,
    surface = Color.White,
    onSurface = TintaNotix,
    surfaceVariant = Color(0xFFE5ECE7),
    onSurfaceVariant = Color(0xFF4D6760),
    outline = Color(0xFF5C756D),
    outlineVariant = Color(0xFFD3E0D8),
    error = Color(0xFF9D302B)
)

@Composable
fun TemaNotix(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, content = content)
}
