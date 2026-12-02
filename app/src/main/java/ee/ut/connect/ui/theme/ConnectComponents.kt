package ee.ut.connect.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

@Composable
fun ConnectBackdrop(login: Boolean = false, chat: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val style = LocalConnectThemeStyle.current
    val background = MaterialTheme.colorScheme.background
    val opacity = when {
        login -> listOf(.25f, .52f, .82f)
        chat -> listOf(.54f, .68f, .83f)
        else -> listOf(.52f, .66f, .80f)
    }
    Box(Modifier.fillMaxSize().background(background)) {
        Image(
            painter = painterResource(style.backgroundImage),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(opacity.map { background.copy(alpha = it) })))
        content()
    }
}

@Composable
fun InitialAvatar(name: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val accents = listOf(
        colors.primaryContainer to colors.onPrimaryContainer,
        colors.secondaryContainer to colors.onSecondaryContainer,
        colors.tertiaryContainer to colors.onTertiaryContainer,
    )
    val index = (name.hashCode() and Int.MAX_VALUE) % accents.size
    val (background, foreground) = accents[index]
    Box(
        modifier.size(52.dp).clip(CircleShape).background(background).border(1.dp, colors.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = foreground)
    }
}

@Composable
fun connectFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = .96f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = .88f),
    disabledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = .88f),
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
)

@Composable
fun ConnectButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier.heightIn(min = 52.dp),
        content = content,
    )
}

@Composable
fun ConnectDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.outlineVariant)
}
