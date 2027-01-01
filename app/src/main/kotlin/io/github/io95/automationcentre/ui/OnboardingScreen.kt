package io.github.io95.automationcentre.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.io95.automationcentre.R
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first

private const val STEPS = 4

/** First start: what the app does, location, live wallpaper, first pair. */
@Composable
fun OnboardingScreen(onCreatePair: () -> Unit, onLater: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(1) }
    BackHandler(enabled = step > 1) { step-- }
    val skip = { step = STEPS }

    // Every step starts with its own state, scrolled to the top
    key(step) {
        when (step) {
            1 -> WelcomeStep(onNext = { step = 2 }, onSkip = skip)
            2 -> LocationStep(onNext = { step = 3 }, onSkip = skip)
            3 -> WallpaperStep(onNext = { step = 4 }, onSkip = skip)
            else -> DoneStep(onCreatePair, onLater)
        }
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit, onSkip: () -> Unit) = OnboardingStep(
    number = 1,
    title = stringResource(R.string.onboarding_welcome_title),
    text = stringResource(R.string.onboarding_welcome_text),
    onSkip = onSkip,
    picture = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val (light, dark) = stringResource(R.string.example_light) to stringResource(R.string.example_dark)
            PhoneFrame(R.drawable.default_wallpaper_light, light, 120.dp, 240.dp)
            PhoneFrame(R.drawable.default_wallpaper_dark, dark, 120.dp, 240.dp, Modifier.padding(top = 32.dp))
        }
    },
) {
    Button(onNext, WideButton) { Text(stringResource(R.string.onboarding_start)) }
}

@Composable
private fun LocationStep(
    onNext: () -> Unit,
    onSkip: () -> Unit,
    viewModel: LocationViewModel = locationViewModel(),
) {
    val requestLocation = rememberLocationRequest(viewModel)
    LaunchedEffect(viewModel) {
        // The first value is what was stored before, coming back to this step must not lead away again
        viewModel.location.distinctUntilChanged().drop(1).first { it != null }
        onNext()
    }
    OnboardingStep(
        number = 2,
        title = stringResource(R.string.onboarding_location_title),
        text = stringResource(R.string.onboarding_location_text),
        onSkip = onSkip,
        picture = {
            Box(
                Modifier.size(96.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_location),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
    ) {
        val locating = viewModel.locating
        Button(requestLocation, WideButton, enabled = !locating) {
            Text(
                stringResource(if (locating) R.string.location_locating else R.string.onboarding_allow_location),
                textAlign = TextAlign.Center,
            )
        }
        SecondaryButton(stringResource(R.string.choose_city_yourself), viewModel::chooseCity)
    }
}

/** Goes on once the wallpaper is set. Whoever cancels the preview stays here and can try again or skip. */
@Composable
private fun WallpaperStep(onNext: () -> Unit, onSkip: () -> Unit) {
    val context = LocalContext.current
    val status = rememberWallpaperStatus()
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(opened, status) {
        if (opened && status != WallpaperStatus.NOT_SET) onNext()
    }
    OnboardingStep(
        number = 3,
        title = stringResource(R.string.onboarding_wallpaper_title),
        text = stringResource(R.string.onboarding_wallpaper_text),
        onSkip = onSkip,
        picture = {
            Box(Modifier.width(170.dp).clearAndSetSemantics {}, contentAlignment = Alignment.BottomCenter) {
                PhoneFrame(R.drawable.default_wallpaper_light, null, 170.dp, 300.dp)
                // Looks like the button in the preview of Android, which is the same in both designs
                Text(
                    stringResource(R.string.set_wallpaper),
                    modifier = Modifier
                        .padding(20.dp)
                        .background(Color.White, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    color = Color(0xFF2B2420),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
    ) {
        Button(
            onClick = {
                opened = true
                openWallpaperPreview(context)
            },
            modifier = WideButton,
        ) { Text(stringResource(R.string.open_wallpaper_preview)) }
    }
}

@Composable
private fun DoneStep(onCreatePair: () -> Unit, onLater: () -> Unit) = OnboardingStep(
    number = 4,
    title = stringResource(R.string.onboarding_done_title),
    text = stringResource(R.string.onboarding_done_text),
    onSkip = null,
    picture = { SunAndMoon(circle = 96.dp, sun = 36.dp, moon = 30.dp) },
) {
    Button(onCreatePair, WideButton) { Text(stringResource(R.string.create_first_pair)) }
    SecondaryButton(stringResource(R.string.later), onLater)
}

@Composable
private fun OnboardingStep(
    number: Int,
    title: String,
    text: String,
    onSkip: (() -> Unit)?,
    picture: @Composable () -> Unit,
    buttons: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterEnd) {
            if (onSkip != null) TextButton(onSkip) { Text(stringResource(R.string.skip)) }
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            picture()
            Text(
                title,
                modifier = Modifier.padding(top = 16.dp).semantics { heading() },
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = buttons)
        StepDots(number, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 24.dp))
    }
}

@Composable
private fun StepDots(number: Int, modifier: Modifier) {
    val label = stringResource(R.string.onboarding_step, number, STEPS)
    Row(modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val colors = MaterialTheme.colorScheme
        for (i in 1..STEPS) {
            val (width, color) = if (i == number) 24.dp to colors.primary else 8.dp to colors.surfaceVariant
            Box(Modifier.size(width, 8.dp).background(color, CircleShape))
        }
    }
}

@Composable
private fun PhoneFrame(
    @DrawableRes wallpaper: Int,
    label: String?,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Image(
        painterResource(wallpaper),
        contentDescription = label,
        modifier = modifier.size(width, height).clip(shape).border(4.dp, MaterialTheme.colorScheme.onSurface, shape),
        contentScale = ContentScale.Crop,
    )
}

@Composable
private fun SecondaryButton(label: String, onClick: () -> Unit) = OutlinedButton(
    onClick = onClick,
    modifier = WideButton,
    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
) { Text(label) }

private val WideButton = Modifier.fillMaxWidth().heightIn(min = 52.dp)
