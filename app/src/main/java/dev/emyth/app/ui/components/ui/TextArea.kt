/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.dokar.sonner.ToastType
import dev.emyth.app.ui.components.rite.riteEdgeLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.FileImport
import me.rerere.hugeicons.stroke.FullScreen
import dev.emyth.app.R
import dev.emyth.app.ui.context.LocalToaster
import dev.emyth.app.ui.modifier.onClick
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite

/**
 * A multi-line text input component with a header and file import functionality.
 *
 * @param state The TextFieldState to manage the text input
 * @param modifier Modifier for the component
 * @param label The header label text
 * @param placeholder Placeholder text for the input field
 * @param minLines Minimum number of lines to display
 * @param maxLines Maximum number of lines to display
 * @param enabled Whether the text field is enabled
 * @param readOnly Whether the text field is read-only
 * @param supportedFileTypes Array of MIME types to filter in file picker (default: text files)
 * @param enableFullscreen Whether to enable fullscreen editing mode
 * @param onImportError Callback when file import fails (optional)
 */
@Composable
fun TextArea(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "",
    placeholder: String = "",
    minLines: Int = 5,
    maxLines: Int = 10,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    supportedFileTypes: Array<String> = arrayOf("text/*", "application/json"),
    enableFullscreen: Boolean = true,
    onImportError: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    var isFullScreen by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                try {
                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()
                            ?.use { reader -> reader.readText() }
                            ?: error("Failed to read file")
                    }
                    state.setTextAndPlaceCursorAtEnd(content)
                    toaster.show(context.getString(R.string.text_area_import_success), type = ToastType.Success)
                } catch (e: Exception) {
                    e.printStackTrace()
                    val errorMessage = e.message ?: context.getString(R.string.text_area_import_failed)
                    onImportError?.invoke(errorMessage) ?: toaster.show(
                        message = errorMessage,
                        type = ToastType.Error
                    )
                }
            }
        }
    }


    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Header with label, fullscreen and import button
        if (label.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    color = Rite.SilverDim.copy(alpha = 0.62f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    letterSpacing = 1.8.sp,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (enableFullscreen) {
                        Icon(
                            imageVector = HugeIcons.FullScreen,
                            contentDescription = stringResource(R.string.text_area_fullscreen_edit),
                            modifier = Modifier
                                .onClick(onClick = {
                                    isFullScreen = true
                                })
                                .size(24.dp)
                        )
                    }

                    Icon(
                        imageVector = HugeIcons.FileImport,
                        contentDescription = stringResource(R.string.text_area_import_from_file),
                        modifier = Modifier
                            .onClick(onClick = {
                                filePickerLauncher.launch(supportedFileTypes)
                            })
                            .size(24.dp)
                    )
                }
            }

            // Multi-line text input
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SlabShape)
                    .background(Rite.Slate.copy(alpha = 0.85f))
                    .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.16f))
                    .padding(12.dp)
            ) {
            OutlinedTextField(
                state = state,
                    modifier = Modifier.fillMaxWidth(),
                placeholder = if (placeholder.isNotEmpty()) {
                        {
                            Text(
                                text = placeholder,
                                color = Rite.SilverDim.copy(alpha = 0.35f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 12.5.sp,
                            )
                        }
                } else null,
                lineLimits = TextFieldLineLimits.MultiLine(
                    minHeightInLines = minLines,
                    maxHeightInLines = maxLines
                ),
                enabled = enabled,
                    readOnly = readOnly,
                    shape = SlabShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = Rite.SilverBlue,
                        focusedTextColor = Rite.Silver,
                        unfocusedTextColor = Rite.Silver.copy(alpha = 0.9f),
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontSize = 13.sp,
                        lineHeight = 21.sp,
                    ),
            )
            }
        }
    }

    // Fullscreen editor dialog
    if (isFullScreen) {
        FullScreenTextEditor(
            state = state,
            label = label,
            placeholder = placeholder,
            onDismiss = { isFullScreen = false }
        )
    }
}

@Composable
private fun FullScreenTextEditor(
    state: TextFieldState,
    label: String,
    placeholder: String,
    onDismiss: () -> Unit
) {
    var editingText by remember(state.text.toString()) {
        mutableStateOf(state.text.toString())
    }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Bottom
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxHeight(0.9f),
                shape = SlabShape,
                color = Rite.Float,
                contentColor = Rite.Silver,
            ) {
                Column(
                    modifier = Modifier
                        .padding(8.dp)
                        .fillMaxSize(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row {
                        TextButton(
                            shape = RoundedCornerShape(1.dp),
                            onClick = {
                                state.setTextAndPlaceCursorAtEnd(editingText)
                                onDismiss()
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.text_area_save),
                                color = Rite.Silver,
                                fontFamily = FontFamily.Serif,
                                letterSpacing = 1.4.sp,
                            )
                        }
                    }
                    TextField(
                        value = editingText,
                        onValueChange = { editingText = it },
                        modifier = Modifier
                            .imePadding()
                            .fillMaxSize(),
                        shape = SlabShape,
                        placeholder = if (placeholder.isNotEmpty()) {
                            {
                                Text(
                                    text = placeholder,
                                    color = Rite.SilverDim.copy(alpha = 0.35f),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 13.sp,
                                )
                            }
                        } else if (label.isNotEmpty()) {
                            {
                                Text(
                                    text = label,
                                    color = Rite.SilverDim.copy(alpha = 0.35f),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 13.sp,
                                )
                            }
                        } else null,
                        colors = TextFieldDefaults.colors().copy(
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            cursorColor = Rite.SilverBlue,
                            focusedTextColor = Rite.Silver,
                            unfocusedTextColor = Rite.Silver,
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontSize = 13.sp,
                            lineHeight = 22.sp,
                        ),
                    )
                }
            }
        }
    }
}

private val SlabShape = RoundedCornerShape(1.dp)
