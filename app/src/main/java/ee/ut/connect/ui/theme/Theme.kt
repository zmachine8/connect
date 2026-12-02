package ee.ut.connect.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import ee.ut.connect.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

enum class ConnectThemeStyle(val label: String, val backgroundImage: Int, val backgroundColor: Color) {
    WARM_EMBER("Warm Ember", R.drawable.warm_ember_plaza, Color(0xFF171312)),
    COOL_SLATE("Cool Slate", R.drawable.cool_slate_waterfront, Color(0xFF101A21)),
    SUNNY_CAMPUS("Sunny Campus", R.drawable.sunny_campus, Color(0xFF19231C)),
    AUTUMN_LIBRARY("Autumn Library", R.drawable.autumn_library, Color(0xFF261A17)),
    TWILIGHT_COURTYARD("Twilight Courtyard", R.drawable.twilight_courtyard, Color(0xFF191D32));

    companion object {
        fun fromPreference(value: String?): ConnectThemeStyle =
            entries.firstOrNull { it.name == value } ?: if (value == "MIDNIGHT") COOL_SLATE else WARM_EMBER
    }
}

val Context.connectPreferences by preferencesDataStore(name = "connect-settings")
val ConnectThemePreferenceKey = stringPreferencesKey("theme_style")

val LocalConnectThemeStyle = staticCompositionLocalOf { ConnectThemeStyle.WARM_EMBER }

private val WarmEmberColors = darkColorScheme(
    primary = Color(0xFFF0B68F), onPrimary = Color(0xFF382117),
    primaryContainer = Color(0xFF57342A), onPrimaryContainer = Color(0xFFFFE9DF),
    secondary = Color(0xFFDAB398), onSecondary = Color(0xFF38281F),
    secondaryContainer = Color(0xFF423129), onSecondaryContainer = Color(0xFFFFE6D8),
    tertiary = Color(0xFFE6C47F), onTertiary = Color(0xFF382A11),
    tertiaryContainer = Color(0xFF48381D), onTertiaryContainer = Color(0xFFFFE6B2),
    background = ConnectThemeStyle.WARM_EMBER.backgroundColor, onBackground = Color(0xFFF5E9E3),
    surface = Color(0xFF211A18), onSurface = Color(0xFFF5E9E3),
    surfaceVariant = Color(0xFF382C27), onSurfaceVariant = Color(0xFFDECAC0),
    surfaceContainerLowest = Color(0xFF151110), surfaceContainerLow = Color(0xFF211A18),
    surfaceContainer = Color(0xFF2A211E), surfaceContainerHigh = Color(0xFF342824),
    surfaceContainerHighest = Color(0xFF3D312C), surfaceTint = Color(0xFFF0B68F),
    outline = Color(0xFFAA8877), outlineVariant = Color(0xFF665046),
    inverseSurface = Color(0xFFF5E9E3), inverseOnSurface = Color(0xFF302420),
    inversePrimary = Color(0xFF8C4B33),
)

private val CoolSlateColors = darkColorScheme(
    primary = Color(0xFF96D4CC), onPrimary = Color(0xFF132D2C),
    primaryContainer = Color(0xFF234743), onPrimaryContainer = Color(0xFFD3F4EF),
    secondary = Color(0xFFABBDC8), onSecondary = Color(0xFF1E2D36),
    secondaryContainer = Color(0xFF293B45), onSecondaryContainer = Color(0xFFDCEBF4),
    tertiary = Color(0xFFABC9DF), onTertiary = Color(0xFF193043),
    tertiaryContainer = Color(0xFF284254), onTertiaryContainer = Color(0xFFD9EDFF),
    background = ConnectThemeStyle.COOL_SLATE.backgroundColor, onBackground = Color(0xFFE4EEF1),
    surface = Color(0xFF17242C), onSurface = Color(0xFFE4EEF1),
    surfaceVariant = Color(0xFF263942), onSurfaceVariant = Color(0xFFBFCDD4),
    surfaceContainerLowest = Color(0xFF0D171D), surfaceContainerLow = Color(0xFF17242C),
    surfaceContainer = Color(0xFF1C2C34), surfaceContainerHigh = Color(0xFF24363E),
    surfaceContainerHighest = Color(0xFF2D4049), surfaceTint = Color(0xFF96D4CC),
    outline = Color(0xFF819EA6), outlineVariant = Color(0xFF435B63),
    inverseSurface = Color(0xFFE4EEF1), inverseOnSurface = Color(0xFF213238),
    inversePrimary = Color(0xFF2D6760),
)

private val SunnyCampusColors = CoolSlateColors.copy(
    primary = Color(0xFFD4E5A0), onPrimary = Color(0xFF263415),
    primaryContainer = Color(0xFF364523), onPrimaryContainer = Color(0xFFE9F3CB),
    secondary = Color(0xFFFFBD9C), onSecondary = Color(0xFF482816),
    secondaryContainer = Color(0xFF4A3428), onSecondaryContainer = Color(0xFFFFE5D6),
    background = ConnectThemeStyle.SUNNY_CAMPUS.backgroundColor,
    onBackground = Color(0xFFEDF1E4),
    surface = Color(0xFF202C22), onSurface = Color(0xFFEDF1E4),
    surfaceVariant = Color(0xFF2E3A30), onSurfaceVariant = Color(0xFFC9D6C2),
    surfaceContainerLowest = Color(0xFF151E17), surfaceContainerLow = Color(0xFF202C22),
    surfaceContainer = Color(0xFF263428), surfaceContainerHigh = Color(0xFF2E3B30),
    surfaceContainerHighest = Color(0xFF39473A), surfaceTint = Color(0xFFD4E5A0),
    outline = Color(0xFF93A588), outlineVariant = Color(0xFF53634F),
)

private val AutumnLibraryColors = WarmEmberColors.copy(
    primary = Color(0xFFFFC475), onPrimary = Color(0xFF432808),
    primaryContainer = Color(0xFF56351E), onPrimaryContainer = Color(0xFFFFE7C8),
    secondary = Color(0xFFEDB49F), onSecondary = Color(0xFF42251B),
    secondaryContainer = Color(0xFF54332A), onSecondaryContainer = Color(0xFFFFDBCC),
    background = ConnectThemeStyle.AUTUMN_LIBRARY.backgroundColor,
    surface = Color(0xFF2B201C),
    surfaceVariant = Color(0xFF403128), onSurfaceVariant = Color(0xFFE2CBBE),
    surfaceContainerLowest = Color(0xFF211612), surfaceContainerLow = Color(0xFF2B201C),
    surfaceContainer = Color(0xFF34261F), surfaceContainerHigh = Color(0xFF403027),
    surfaceContainerHighest = Color(0xFF4E3A30), surfaceTint = Color(0xFFFFC475),
    outline = Color(0xFFAF8A72), outlineVariant = Color(0xFF69503E),
)

private val TwilightCourtyardColors = CoolSlateColors.copy(
    primary = Color(0xFFCECAFF), onPrimary = Color(0xFF302B55),
    primaryContainer = Color(0xFF3B3863), onPrimaryContainer = Color(0xFFF0EDFF),
    secondary = Color(0xFFEEC38F), onSecondary = Color(0xFF432E18),
    secondaryContainer = Color(0xFF49382F), onSecondaryContainer = Color(0xFFFFE5C8),
    background = ConnectThemeStyle.TWILIGHT_COURTYARD.backgroundColor,
    onBackground = Color(0xFFEDEBFA),
    surface = Color(0xFF22263F), onSurface = Color(0xFFEDEBFA),
    surfaceVariant = Color(0xFF363B55), onSurfaceVariant = Color(0xFFCECEE5),
    surfaceContainerLowest = Color(0xFF171B30), surfaceContainerLow = Color(0xFF22263F),
    surfaceContainer = Color(0xFF292D49), surfaceContainerHigh = Color(0xFF343853),
    surfaceContainerHighest = Color(0xFF414663), surfaceTint = Color(0xFFCECAFF),
    outline = Color(0xFF959AB9), outlineVariant = Color(0xFF525776),
)

private val ConnectBodyFont = FontFamily(Font(R.font.lato_regular))
private val baseTypography = Typography()
private val ConnectTypography = baseTypography.copy(
    displaySmall = baseTypography.displaySmall.copy(fontFamily = ConnectBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 46.sp, letterSpacing = 0.5.sp),
    headlineMedium = baseTypography.headlineMedium.copy(fontFamily = ConnectBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 30.sp),
    titleLarge = baseTypography.titleLarge.copy(fontFamily = ConnectBodyFont, fontWeight = FontWeight.SemiBold),
    titleMedium = baseTypography.titleMedium.copy(fontFamily = ConnectBodyFont, fontSize = 18.sp),
    bodyLarge = baseTypography.bodyLarge.copy(fontFamily = ConnectBodyFont),
    bodyMedium = baseTypography.bodyMedium.copy(fontFamily = ConnectBodyFont),
    bodySmall = baseTypography.bodySmall.copy(fontFamily = ConnectBodyFont),
    labelLarge = baseTypography.labelLarge.copy(fontFamily = ConnectBodyFont),
    labelMedium = baseTypography.labelMedium.copy(fontFamily = ConnectBodyFont),
    labelSmall = baseTypography.labelSmall.copy(fontFamily = ConnectBodyFont),
)
@Composable
fun ConnectTheme(style: ConnectThemeStyle = ConnectThemeStyle.WARM_EMBER, content: @Composable () -> Unit) {
    val colors = when (style) {
        ConnectThemeStyle.WARM_EMBER -> WarmEmberColors
        ConnectThemeStyle.COOL_SLATE -> CoolSlateColors
        ConnectThemeStyle.SUNNY_CAMPUS -> SunnyCampusColors
        ConnectThemeStyle.AUTUMN_LIBRARY -> AutumnLibraryColors
        ConnectThemeStyle.TWILIGHT_COURTYARD -> TwilightCourtyardColors
    }
    CompositionLocalProvider(LocalConnectThemeStyle provides style) {
        MaterialTheme(
            colorScheme = colors,
            typography = ConnectTypography,
            shapes = Shapes(
                small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(16.dp),
                large = RoundedCornerShape(22.dp),
            ),
        ) {
            Surface(color = colors.background, content = content)
        }
    }
}
