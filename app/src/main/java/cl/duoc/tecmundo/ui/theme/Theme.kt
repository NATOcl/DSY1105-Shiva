package cl.duoc.tecmundo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// esquema claro con la paleta de Shiva (sin colores dinamicos, para que siempre se vea igual)
private val ShivaColorScheme = lightColorScheme(
    primary = ShivaColors.Forest,
    onPrimary = Color.White,
    primaryContainer = ShivaColors.Sage,
    onPrimaryContainer = ShivaColors.ForestDark,
    secondary = ShivaColors.Wheat,
    onSecondary = ShivaColors.ForestDark,
    secondaryContainer = ShivaColors.WheatSoft,
    onSecondaryContainer = ShivaColors.ForestDark,
    background = ShivaColors.Canvas,
    onBackground = ShivaColors.ForestDark,
    surface = Color.White,
    onSurface = ShivaColors.ForestDark,
    surfaceVariant = ShivaColors.SageSoft,
    onSurfaceVariant = ShivaColors.MutedText,
    outline = ShivaColors.Outline,
    outlineVariant = ShivaColors.Border,
    error = ShivaColors.Error
)

// tema general que envuelve toda la app
@Composable
fun TecMundoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ShivaColorScheme,
        typography = Typography,
        content = content
    )
}
