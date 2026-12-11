package io.github.samuellct.odalo.ui.expense

import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.data.photo.PhotoReducer
import io.github.samuellct.odalo.ui.components.HairlineWidth
import io.github.samuellct.odalo.ui.components.SectionLabel
import io.github.samuellct.odalo.ui.components.SpaceSm
import io.github.samuellct.odalo.ui.components.SpaceXs

/** Reads the picture of a form photo at most this large on its long side; null when unreadable. */
typealias PhotoLoader = suspend (FormPhoto, Int) -> Bitmap?

private val ThumbnailHeight = 160.dp
private const val THUMBNAIL_SIDE_PX = 720
private const val MAX_ZOOM = 5f

/**
 * The invoice of an expense: its thumbnail, which opens the full view, and the buttons to take a
 * photo, choose an image or remove it. [busy] shows a progress bar while a picture is reduced.
 */
@Composable
fun InvoicePhotoField(
    photo: FormPhoto?,
    busy: Boolean,
    failed: Boolean,
    load: PhotoLoader,
    onTake: () -> Unit,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    var viewing by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(SpaceSm)) {
        SectionLabel(stringResource(R.string.field_invoice))
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        photo?.let { Thumbnail(it, load, onOpen = { viewing = true }) }
        // One full-width stack: each label fits on its line at any font scale.
        PhotoAction(R.string.action_take_photo, enabled = !busy, onClick = onTake)
        PhotoAction(R.string.action_pick_photo, enabled = !busy, onClick = onPick)
        if (photo != null) {
            TextButton(onClick = onRemove, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_remove_photo))
            }
        }
        if (failed) {
            Text(
                stringResource(R.string.error_photo_unreadable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
    if (viewing && photo != null) InvoiceViewer(photo, load, onClose = { viewing = false })
}

@Composable
private fun PhotoAction(@StringRes label: Int, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, shape = RectangleShape, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(label))
    }
}

@Composable
private fun Thumbnail(photo: FormPhoto, load: PhotoLoader, onOpen: () -> Unit) {
    val image by rememberPicture(photo, THUMBNAIL_SIDE_PX, load)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(ThumbnailHeight)
            .border(HairlineWidth, MaterialTheme.colorScheme.outlineVariant)
            .clickable(
                role = Role.Image,
                onClickLabel = stringResource(R.string.action_open_invoice),
                onClick = onOpen,
            ),
    ) {
        image?.let {
            Image(
                bitmap = it,
                contentDescription = stringResource(R.string.action_open_invoice),
                contentScale = ContentScale.Crop,
                // The top of an invoice holds the garage, the date and the number: show it.
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** The invoice on a black screen, zoomed with two fingers and moved once zoomed in. */
@Composable
private fun InvoiceViewer(photo: FormPhoto, load: PhotoLoader, onClose: () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val image by rememberPicture(photo, PhotoReducer.MAX_SIDE_PX, load)
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, MAX_ZOOM)
                        offset = if (scale == 1f) Offset.Zero else offset + pan
                    }
                },
        ) {
            image?.let {
                Image(
                    bitmap = it,
                    contentDescription = stringResource(R.string.field_invoice),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(SpaceXs),
            ) {
                Icon(
                    painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_close),
                    tint = Color.White,
                )
            }
        }
    }
}

@Composable
private fun rememberPicture(photo: FormPhoto, maxSidePx: Int, load: PhotoLoader) =
    produceState<ImageBitmap?>(initialValue = null, photo, maxSidePx) {
        value = load(photo, maxSidePx)?.asImageBitmap()
    }
