package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.data.BeautizyCatalog
import com.example.data.ProPhotoStore
import com.example.data.SalonCatalog
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.strings.BilingualStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A gallery photo: one the professional took or chose on the phone ("file:<key>.jpg"),
 * or one of the app's own pictures.
 */
@Composable
fun GalleryPhoto(
    drawableKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    previewSide: Int = 720
) {
    val photoKey = remember(drawableKey) { SalonCatalog.photoKeyOf(drawableKey) }
    if (photoKey == null) {
        Image(
            painter = painterResource(id = BeautizyCatalog.resolveDrawable(drawableKey)),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
        return
    }
    val context = LocalContext.current
    val picture by produceState<ImageBitmap?>(initialValue = null, photoKey, previewSide) {
        value = withContext(Dispatchers.IO) {
            ProPhotoStore(context.applicationContext).preview(photoKey, previewSide)?.asImageBitmap()
        }
    }
    PictureOrPlaceholder(picture, contentDescription, modifier, contentScale)
}

/** A picture kept on the test server, loaded with [load] (null address: nothing to show). */
@Composable
fun ServerPicture(
    url: String?,
    load: suspend (String) -> Bitmap?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val picture by produceState<ImageBitmap?>(initialValue = null, url) {
        value = url?.let { load(it)?.asImageBitmap() }
    }
    PictureOrPlaceholder(picture, contentDescription, modifier, contentScale)
}

@Composable
private fun PictureOrPlaceholder(
    picture: ImageBitmap?,
    contentDescription: String?,
    modifier: Modifier,
    contentScale: ContentScale
) {
    if (picture != null) {
        Image(bitmap = picture, contentDescription = contentDescription, contentScale = contentScale, modifier = modifier)
    } else {
        val colors = LocalDzDesignTokens.current.colors
        Box(modifier = modifier.background(colors.surfaceBeige), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.PhotoLibrary,
                contentDescription = contentDescription,
                tint = colors.inkSecondary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/**
 * "Prendre une photo" (camera) and "Choisir dans la galerie" (the phone's photos). The photo is
 * handed to [onPhoto]; the app keeps its own copy (nothing is changed in the phone's gallery).
 */
@Composable
fun RealPhotoButtons(
    strings: BilingualStrings,
    newCameraUri: () -> Uri?,
    onPhoto: (Uri) -> Unit,
    onProblem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (saved && uri != null) onPhoto(uri)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhoto(uri)
    }
    val noApp = strings.pick(
        "Aucune application ne peut faire cela sur ce téléphone.",
        "لا يوجد تطبيق يمكنه القيام بذلك على هذا الهاتف.",
        "No app on this phone can do that."
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PremiumButton(
            text = strings.pick("Prendre une photo", "التقاط صورة", "Take a photo"),
            leadingIcon = Icons.Default.PhotoCamera,
            onClick = {
                val uri = newCameraUri()
                if (uri == null) {
                    onProblem(noApp)
                } else {
                    pendingCameraUri = uri
                    try {
                        camera.launch(uri)
                    } catch (_: ActivityNotFoundException) {
                        pendingCameraUri = null
                        onProblem(noApp)
                    } catch (_: SecurityException) {
                        pendingCameraUri = null
                        onProblem(noApp)
                    }
                }
            },
            style = PremiumButtonStyle.PRIMARY,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_take_photo_btn")
        )
        PremiumButton(
            text = strings.pick("Choisir dans la galerie", "اختيار من المعرض", "Choose from gallery"),
            leadingIcon = Icons.Default.PhotoLibrary,
            onClick = {
                try {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } catch (_: ActivityNotFoundException) {
                    onProblem(noApp)
                }
            },
            style = PremiumButtonStyle.OUTLINED,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_pick_photo_btn")
        )
        Text(
            text = strings.pick(
                "La photo est ajoutée avec la légende et le tag écrits au-dessus.",
                "تُضاف الصورة مع الوصف والوسم المكتوبين أعلاه.",
                "The photo is added with the caption and tag written above."
            ),
            style = MaterialTheme.typography.labelSmall,
            color = LocalDzDesignTokens.current.colors.inkSecondary
        )
    }
}
