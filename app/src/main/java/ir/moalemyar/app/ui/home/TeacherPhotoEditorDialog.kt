package ir.moalemyar.app.ui.home

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.moalemyar.app.ui.theme.MoalemYarColors

@Composable
internal fun TeacherPhotoEditorDialog(
    sourceBitmap: Bitmap,
    onPickAnotherPhoto: () -> Unit,
    onDeletePhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (rotation: Float, zoom: Float, offsetX: Float, offsetY: Float) -> Unit
) {
    var rotation by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var zoom by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var offsetX by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var offsetY by remember(sourceBitmap) { mutableFloatStateOf(0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "تنظیم تصویر پروفایل",
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    bitmap = sourceBitmap.asImageBitmap(),
                    contentDescription = "پیش‌نمایش تصویر پروفایل",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(184.dp)
                        .clip(CircleShape)
                        .background(MoalemYarColors.ForestDeep)
                        .border(2.dp, MoalemYarColors.Gold, CircleShape)
                        .graphicsLayer {
                            rotationZ = rotation
                            scaleX = zoom
                            scaleY = zoom
                            translationX = offsetX * size.width
                            translationY = offsetY * size.height
                        }
                )

                Text("چرخش تصویر", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = rotation,
                    onValueChange = { rotation = it },
                    valueRange = -180f..180f
                )
                Text("بزرگ‌نمایی", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = zoom,
                    onValueChange = { zoom = it },
                    valueRange = 1f..3f
                )
                Text("جابجایی افقی", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = offsetX,
                    onValueChange = { offsetX = it },
                    valueRange = -0.8f..0.8f
                )
                Text("جابجایی عمودی", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = offsetY,
                    onValueChange = { offsetY = it },
                    valueRange = -0.8f..0.8f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = {
                        rotation = 0f
                        zoom = 1f
                        offsetX = 0f
                        offsetY = 0f
                    }) {
                        Text("بازنشانی")
                    }
                    TextButton(onClick = onPickAnotherPhoto) {
                        Text("انتخاب عکس دیگر")
                    }
                }
                TextButton(onClick = onDeletePhoto) {
                    Text("حذف عکس پروفایل", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(rotation, zoom, offsetX, offsetY) }) {
                Text("ذخیره تصویر")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
