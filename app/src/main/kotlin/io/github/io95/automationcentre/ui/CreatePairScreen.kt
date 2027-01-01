package io.github.io95.automationcentre.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.io95.automationcentre.R

private const val MAX_DESCRIPTION = 120

@Composable
fun CreatePairScreen(onClose: () -> Unit, viewModel: CreatePairViewModel = viewModel()) {
    if (viewModel.saved) {
        val context = LocalContext.current
        var answered by rememberSaveable { mutableStateOf(false) }
        if (viewModel.isNew && !answered && rememberWallpaperStatus() == WallpaperStatus.NOT_SET) {
            UseAsWallpaperDialog(
                onLater = { answered = true },
                onPreview = {
                    answered = true
                    viewModel.activate()
                    openWallpaperPreview(context)
                },
            )
        } else {
            LaunchedEffect(Unit) { onClose() }
        }
    }

    AppScaffold(
        title = stringResource(if (viewModel.isNew) R.string.create_title else R.string.edit_title),
        navigationIcon = { AppIconButton(R.drawable.ic_close, stringResource(R.string.cancel), onClose) },
    ) { padding ->
        if (!viewModel.ready) return@AppScaffold
        Column(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ImagePicker(viewModel.light, stringResource(R.string.light_image), R.drawable.ic_sun, Modifier.weight(1f))
                ImagePicker(viewModel.dark, stringResource(R.string.dark_image), R.drawable.ic_moon, Modifier.weight(1f))
            }
            TextInputs(viewModel)
            Text(
                stringResource(R.string.images_are_copied),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.weight(1f))
            Actions(canSave = viewModel.canSave, onCancel = onClose, onSave = viewModel::save)
        }
    }
}

@Composable
private fun UseAsWallpaperDialog(onLater: () -> Unit, onPreview: () -> Unit) {
    AlertDialog(
        onDismissRequest = onLater,
        icon = { Icon(painterResource(R.drawable.ic_image), contentDescription = null) },
        title = { Text(stringResource(R.string.use_as_wallpaper_title)) },
        text = { Text(stringResource(R.string.use_as_wallpaper_text)) },
        confirmButton = { TextButton(onPreview) { Text(stringResource(R.string.open_wallpaper_preview)) } },
        dismissButton = { TextButton(onLater) { Text(stringResource(R.string.use_as_wallpaper_later)) } },
    )
}

@Composable
private fun ImagePicker(
    slot: CreatePairViewModel.ImageSlot,
    label: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
) {
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let(slot::choose) }
    val pick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(icon), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
        val path = slot.path
        when {
            slot.copying -> EmptySlot { CircularProgressIndicator() }
            path == null -> EmptySlot { ChooseImage(label, pick) }
            else -> ChosenImage(path, label, pick)
        }
    }
    if (slot.unusable) {
        UnusableImageDialog(
            onDismiss = slot::dismissUnusable,
            onChooseOther = {
                slot.dismissUnusable()
                pick()
            },
        )
    }
}

@Composable
private fun EmptySlot(content: @Composable ColumnScope.() -> Unit) {
    val outline = MaterialTheme.colorScheme.outline
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 260.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
            .drawBehind { drawDashedOutline(outline) }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

private fun DrawScope.drawDashedOutline(color: Color) {
    val width = 2.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        cornerRadius = CornerRadius(15.dp.toPx()),
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * width, 2 * width))),
    )
}

@Composable
private fun ChooseImage(label: String, onPick: () -> Unit) {
    val description = stringResource(R.string.choose_from_gallery, label)
    Text(
        stringResource(R.string.no_image),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyMedium,
    )
    Button(
        onClick = onPick,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Icon(painterResource(R.drawable.ic_image), null, Modifier.size(16.dp))
        Text(stringResource(R.string.gallery), Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun ChosenImage(path: String, label: String, onPick: () -> Unit) {
    val description = stringResource(R.string.change_image, label)
    Box(Modifier.fillMaxWidth().height(260.dp).clip(MaterialTheme.shapes.medium)) {
        StoredImage(path, label, Modifier.fillMaxSize())
        Button(
            onClick = onPick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .semantics { contentDescription = description },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
            Text(stringResource(R.string.change))
        }
    }
}

@Composable
private fun TextInputs(viewModel: CreatePairViewModel) {
    val shape = RoundedCornerShape(8.dp)
    val keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    OutlinedTextField(
        state = viewModel.title,
        modifier = Modifier.fillMaxWidth(),
        labelPosition = TextFieldLabelPosition.Above(),
        label = { Text(stringResource(R.string.pair_title)) },
        keyboardOptions = keyboard,
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = shape,
    )
    OutlinedTextField(
        state = viewModel.description,
        modifier = Modifier.fillMaxWidth(),
        labelPosition = TextFieldLabelPosition.Above(),
        label = { Text(stringResource(R.string.pair_description)) },
        placeholder = { Text(stringResource(R.string.pair_description_hint)) },
        supportingText = {
            Text(
                stringResource(R.string.character_count, viewModel.description.text.length, MAX_DESCRIPTION),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
        },
        inputTransformation = LimitDescription,
        keyboardOptions = keyboard,
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3, maxHeightInLines = 5),
        shape = shape,
    )
}

/** Cuts off what is too long instead of rejecting a whole paste, and never cuts an emoji in half. */
private val LimitDescription = InputTransformation {
    if (length > MAX_DESCRIPTION) {
        val end = if (charAt(MAX_DESCRIPTION - 1).isHighSurrogate()) MAX_DESCRIPTION - 1 else MAX_DESCRIPTION
        replace(end, length, "")
    }
}

@Composable
private fun Actions(canSave: Boolean, onCancel: () -> Unit, onSave: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurface)
            }
            Button(
                onClick = onSave,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Text(stringResource(R.string.save))
            }
        }
        Text(
            stringResource(R.string.save_hint),
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun UnusableImageDialog(onDismiss: () -> Unit, onChooseOther: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_warning), contentDescription = null) },
        title = { Text(stringResource(R.string.image_unusable_title)) },
        text = { Text(stringResource(R.string.image_unusable_text)) },
        confirmButton = { TextButton(onChooseOther) { Text(stringResource(R.string.choose_other_image)) } },
    )
}
