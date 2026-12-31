package io.github.io95.automationcentre.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.io95.automationcentre.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val PREVIEW_WIDTH = 160
private const val PREVIEW_HEIGHT = 336

/** How the image looks behind clock, widgets and app icons. */
@Composable
fun ScreenPreviews(path: String, dark: Boolean) {
    val clock = if (dark) "21:42" else "08:42"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
        Preview(path, dark, stringResource(R.string.lock_screen)) { LockScreen(clock) }
        Preview(path, dark, stringResource(R.string.home_screen)) { HomeScreen(clock) }
    }
}

@Composable
private fun RowScope.Preview(path: String, dark: Boolean, name: String, content: @Composable () -> Unit) {
    val description = stringResource(R.string.preview_of, name, stringResource(if (dark) R.string.dark else R.string.light))
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier.weight(1f, fill = false).widthIn(max = PREVIEW_WIDTH.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(
            Modifier
                .aspectRatio(PREVIEW_WIDTH / PREVIEW_HEIGHT.toFloat())
                .clip(shape)
                .clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Image
                },
        ) {
            StoredImage(path, description, Modifier.fillMaxSize())
            // A picture of a screen: shrinks as a whole on small devices and ignores the font size
            val density = Density(constraints.maxWidth / PREVIEW_WIDTH.toFloat(), fontScale = 1f)
            CompositionLocalProvider(LocalDensity provides density, content = content)
            Box(Modifier.fillMaxSize().border(4.dp, MaterialTheme.colorScheme.onSurface, shape))
        }
        Text(name, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun LockScreen(clock: String) {
    val style = TextStyle(
        color = Color.White,
        shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 1f), blurRadius = 3f),
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 92.dp, bottom = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(PreviewDate.format(LocalDate.now()), style = style.copy(fontSize = 11.sp))
        Text(clock, style = style.copy(fontSize = 52.sp, lineHeight = 56.sp, fontWeight = FontWeight.Light))
        Spacer(Modifier.weight(1f))
        Circle(28, alpha = 0.25f)
    }
}

@Composable
private fun HomeScreen(clock: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(start = 18.dp, top = 28.dp, end = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            val style = TextStyle(color = Color(0xFF2B2420))
            Text(clock, style = style.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium))
            Text(stringResource(R.string.widget), style = style.copy(fontSize = 9.sp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) { AppIcons(alpha = 0.75f) }
        }
        Spacer(Modifier.weight(1f))
        AppIcons(
            alpha = 0.85f,
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                .padding(horizontal = 4.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun AppIcons(alpha: Float, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
        repeat(4) { Circle(26, alpha) }
    }
}

@Composable
private fun Circle(size: Int, alpha: Float) =
    Box(Modifier.size(size.dp).background(Color.White.copy(alpha = alpha), CircleShape))

private val PreviewDate = DateTimeFormatter.ofPattern("EEE, d. MMM", Locale.GERMAN)
