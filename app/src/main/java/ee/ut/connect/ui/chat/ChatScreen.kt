package ee.ut.connect.ui.chat

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ee.ut.connect.ui.theme.connectFieldColors
import ee.ut.connect.ui.theme.AdaptiveContent
import ee.ut.connect.ui.theme.ConnectBackdrop
import ee.ut.connect.ui.theme.InitialAvatar
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import ee.ut.connect.R
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.createSavedStateHandle
import ee.ut.connect.data.repository.FirestoreChatRepository
import ee.ut.connect.data.repository.GroupRepository
import com.google.firebase.auth.FirebaseAuth
import java.io.ByteArrayOutputStream
import java.io.File
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface

internal data class SelectedDocument(val name: String, val mimeType: String, val bytes: ByteArray)

@Composable
fun ChatRoute(conversationId: String, displayName: String, onBack: () -> Unit, isGroup: Boolean = false, username: String = "") {
    val key = if (isGroup) "group-$conversationId" else "direct-$conversationId"
    val viewModel: ChatViewModel = viewModel(key = key) {
        val repository = if (isGroup) GroupRepository() else FirestoreChatRepository()
        ChatViewModel(conversationId, repository, createSavedStateHandle())
    }
    val context = LocalContext.current
    val attachments: AttachmentViewModel = viewModel(key = "attachments-$key")
    var captured by attachments::captured
    var pendingFile by attachments::pendingFile
    var selectedDocument by attachments::selectedDocument
    val locationRequest = remember(context) { CurrentChatLocation(context) }
    var sharedLocation by remember { mutableStateOf<android.location.Location?>(null) }
    var showMembers by remember { mutableStateOf(false) }
    DisposableEffect(locationRequest) {
        onDispose {
            locationRequest.cancel()
            viewModel.setLocating(false)
        }
    }

    fun locationAllowed(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun shareLocation() {
        val state = viewModel.uiState
        if (!state.ready || state.locating || state.sending || state.uploading) return
        viewModel.setLocating(true)
        locationRequest.start(locationAllowed(Manifest.permission.ACCESS_FINE_LOCATION)) { result ->
            viewModel.setLocating(false)
            result.onSuccess { sharedLocation = it }
                .onFailure { viewModel.showError(it.message ?: "Could not get your location.") }
        }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (locationAllowed(Manifest.permission.ACCESS_COARSE_LOCATION) || locationAllowed(Manifest.permission.ACCESS_FINE_LOCATION)) {
            shareLocation()
        } else {
            viewModel.showError("Location permission is off. You can enable it in Android Settings.")
        }
    }
    if (showMembers) GroupMembersDialog(conversationId) { showMembers = false }
    sharedLocation?.let { location ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { sharedLocation = null },
            title = { Text("Share this location?") },
            text = {
                Column {
                    Text("Estimated accuracy: ${location.accuracy.toInt().coerceAtLeast(1)} m")
                    if (!locationAllowed(Manifest.permission.ACCESS_FINE_LOCATION)) {
                        TextButton(onClick = {
                            sharedLocation = null
                            locationPermission.launch(arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ))
                        }) { Text("Use precise location") }
                    }
                    ChatLocationMap(location.latitude, location.longitude)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    sharedLocation = null
                    viewModel.sendLocation(location.latitude, location.longitude)
                }) { Text("Share") }
            },
            dismissButton = { TextButton(onClick = { sharedLocation = null }) { Text("Cancel") } },
        )
    }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "Document"
            val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (output.size() <= 200_000) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
                if (bytes == null || bytes.isEmpty() || bytes.size > 200_000)
                    viewModel.showError("Choose a document smaller than 200 KB")
                else {
                    captured = null
                    pendingFile?.delete()
                    pendingFile = null
                    selectedDocument = SelectedDocument(name.take(120), mimeType.take(100), bytes)
                }
            } catch (_: Exception) { viewModel.showError("Could not read the selected document") }
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            captured = pendingFile?.let(::decodeCameraPhoto)
        } else {
            captured = null
            pendingFile?.delete()
            pendingFile = null
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            var sampleSize = 1
            while (maxOf(options.outWidth, options.outHeight) / sampleSize > 1280) sampleSize *= 2
            captured = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            }
            pendingFile?.delete()
            pendingFile = null
        }
    }
    ChatScreen(displayName, viewModel.uiState, onBack, viewModel::updateDraft,
        onCapture = {
            captured = null
            selectedDocument = null
            pendingFile?.delete()
            val directory = File(context.cacheDir, "photos").apply { mkdirs() }
            val file = File.createTempFile("connect-", ".jpg", directory)
            pendingFile = file
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            camera.launch(uri)
        },
        onPickPhoto = { selectedDocument = null; gallery.launch("image/*") },
        onPickDocument = { documentPicker.launch(arrayOf("*/*")) },
        onShareLocation = {
            if (locationAllowed(Manifest.permission.ACCESS_FINE_LOCATION) ||
                locationAllowed(Manifest.permission.ACCESS_COARSE_LOCATION)
            ) shareLocation()
            else locationPermission.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION,
            ))
        },
        showSenderNames = isGroup,
        onMembers = if (isGroup) ({ showMembers = true }) else null,
        onRetry = viewModel::retry,
        username = username,
        photoPreview = captured,
        documentName = selectedDocument?.name,
        onCancelPhoto = { captured = null; pendingFile?.delete(); pendingFile = null },
        onCancelDocument = { selectedDocument = null },
        onSend = {
            val bitmap = captured
            val document = selectedDocument
            if (bitmap == null && document != null) {
                viewModel.sendDocument(document.name, document.mimeType, document.bytes) { success ->
                    if (success) selectedDocument = null
                }
            } else if (bitmap == null) {
                viewModel.send()
            } else {
                val scale = minOf(1f, 640f / maxOf(bitmap.width, bitmap.height))
                val small = Bitmap.createScaledBitmap(bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1), true)
                var bytes = ByteArray(0)
                for (quality in listOf(65, 45, 30)) {
                    bytes = ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
                    if (bytes.size <= 200_000) break
                }
                if (bytes.size > 200_000) {
                    val smaller = Bitmap.createScaledBitmap(small,
                        (small.width * 3 / 4).coerceAtLeast(1), (small.height * 3 / 4).coerceAtLeast(1), true)
                    bytes = ByteArrayOutputStream().also { smaller.compress(Bitmap.CompressFormat.JPEG, 30, it) }.toByteArray()
                }
                viewModel.sendPhoto(bytes) { success ->
                    if (success) { captured = null; pendingFile?.delete(); pendingFile = null }
                }
            }
        },
    )
}

@Composable
fun ChatScreen(
    displayName: String,
    state: ChatUiState,
    onBack: () -> Unit,
    onDraftChanged: (String) -> Unit,
    onSend: () -> Unit,
    onCapture: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickDocument: () -> Unit,
    onShareLocation: () -> Unit,
    photoPreview: Bitmap?,
    documentName: String?,
    onCancelPhoto: () -> Unit,
    onCancelDocument: () -> Unit,
    modifier: Modifier = Modifier,
    showSenderNames: Boolean = false,
    onMembers: (() -> Unit)? = null,
    onRetry: () -> Unit = {},
    username: String = "",
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val dismissKeyboard = {
        focusManager.clearFocus()
        keyboardController?.hide()
        Unit
    }
    val dismissOnTap by rememberUpdatedState(dismissKeyboard)
    var menuExpanded by remember { mutableStateOf(false) }
    var enlargedImage by remember { mutableStateOf<Bitmap?>(null) }
    val lastMessageId = state.messages.lastOrNull()?.id
    LaunchedEffect(lastMessageId) {
        if (lastMessageId != null) listState.animateScrollToItem(state.messages.lastIndex)
    }

    ConnectBackdrop(chat = true) {
        AdaptiveContent(modifier) { compact ->
            Column(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures(onTap = { dismissOnTap() }) },
            ) {
                val slimHeader = compact || keyboardVisible
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(
                                    MaterialTheme.colorScheme.secondaryContainer,
                                    MaterialTheme.colorScheme.surfaceContainer,
                                )))
                                .heightIn(min = if (slimHeader) 48.dp else 64.dp)
                                .padding(end = 16.dp, top = 2.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { dismissKeyboard(); onBack() }) {
                                Icon(painterResource(R.drawable.ic_connect_back), contentDescription = "Back")
                            }
                            if (!slimHeader) InitialAvatar(displayName, Modifier.size(36.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    displayName,
                                    style = if (slimHeader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (username.isNotBlank()) {
                                    Text(
                                        "@$username",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (onMembers != null) {
                                IconButton(onClick = { dismissKeyboard(); onMembers() }) {
                                    Icon(painterResource(R.drawable.ic_connect_members), contentDescription = "Group members")
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = .46f))
                    }
                }
                Column(
                    Modifier.align(Alignment.CenterHorizontally).widthIn(max = 960.dp)
                        .fillMaxWidth().weight(1f)
                        .padding(horizontal = if (compact) 8.dp else 16.dp),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = if (compact) 4.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (state.messages.isEmpty() && !state.loading && !state.fromCache && state.loadError == null) item {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text("No messages yet") }
                        }
                        items(state.messages, key = { it.id }) { message ->
                            val mine = message.senderId == FirebaseAuth.getInstance().currentUser?.uid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
                            ) {
                                Surface(
                                    modifier = Modifier.widthIn(max = 300.dp),
                                    shape = RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (mine) 18.dp else 5.dp,
                                        bottomEnd = if (mine) 5.dp else 18.dp,
                                    ),
                                    color = if (mine) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Column {
                                        if (showSenderNames) {
                                            Text(
                                                if (mine) "You" else message.senderName ?: "Member",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (mine) MaterialTheme.colorScheme.onPrimaryContainer
                                                    else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp),
                                            )
                                        }
                                        if (message.documentBytes != null) {
                                            Column(Modifier.padding(12.dp)) {
                                                Text("📄 ${message.documentName ?: "Document"}")
                                                if (message.text.isNotBlank()) Text(message.text)
                                                TextButton(onClick = {
                                                    dismissKeyboard()
                                                    val file = File(context.cacheDir, "photos/${message.id}").apply {
                                                        parentFile?.mkdirs(); writeBytes(message.documentBytes)
                                                    }
                                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                                        setDataAndType(uri, message.documentMimeType ?: "application/octet-stream")
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    try { context.startActivity(intent) } catch (_: Exception) { }
                                                }) { Text("Open") }
                                            }
                                        } else if (message.latitude != null && message.longitude != null) {
                                            ChatLocationMap(message.latitude, message.longitude)
                                        } else if (message.imageBytes == null) {
                                            Text(message.text, modifier = Modifier.padding(16.dp))
                                        } else {
                                            val bytes = message.imageBytes
                                            val bitmap = remember(message.id) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                                            Column {
                                                if (bitmap != null) Image(bitmap.asImageBitmap(), contentDescription = "Open photo full screen",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.widthIn(max = 240.dp).heightIn(max = 320.dp)
                                                        .size(
                                                            (240f * bitmap.width / maxOf(bitmap.width, bitmap.height)).dp,
                                                            (240f * bitmap.height / maxOf(bitmap.width, bitmap.height)).dp,
                                                        ).clickable { dismissKeyboard(); enlargedImage = bitmap })
                                                else Text("Could not display photo", modifier = Modifier.padding(12.dp))
                                                if (message.text.isNotBlank()) Text(message.text, modifier = Modifier.padding(12.dp))
                                            }
                                        }
                                        if (mine && message.pending) {
                                            Text("Pending", style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (state.loading) CircularProgressIndicator()
                    if (state.fromCache && state.loadError == null && !state.loading) {
                        Text("Offline or connecting. Showing saved messages.", style = MaterialTheme.typography.bodySmall)
                    }
                    state.loadError?.let { message ->
                        Text(message, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onRetry) { Text("Try again") }
                    }
                    if (state.locating) Text("Getting location…")
                    if (state.sending && state.messages.none { it.pending }) Text("Sending…")
                    if (state.error != null) Text(state.error, color = MaterialTheme.colorScheme.error, maxLines = if (compact) 2 else 4, overflow = TextOverflow.Ellipsis)
                    if (state.uploading) Text("Uploading attachment…")
                    if (photoPreview != null) Row(verticalAlignment = Alignment.Top) {
                        Image(photoPreview.asImageBitmap(), contentDescription = "Selected photo", modifier = Modifier.size(if (compact) 48.dp else 80.dp))
                        IconButton(onClick = onCancelPhoto, enabled = !state.uploading) {
                            Text("×", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    if (documentName != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📄 $documentName", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = onCancelDocument, enabled = !state.uploading) { Text("×") }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = .96f), MaterialTheme.shapes.large)
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                    ) {
                        Box {
                            IconButton(onClick = { dismissKeyboard(); menuExpanded = true }, enabled = state.ready && !state.loading && !state.locating && !state.sending && !state.uploading) {
                                Icon(painterResource(R.drawable.ic_connect_add), contentDescription = "Add attachment")
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Photos") }, onClick = { menuExpanded = false; onPickPhoto() })
                                DropdownMenuItem(text = { Text("Camera") }, onClick = { menuExpanded = false; onCapture() })
                                DropdownMenuItem(text = { Text("Location") }, onClick = { menuExpanded = false; onShareLocation() })
                                DropdownMenuItem(text = { Text("Document") }, onClick = { menuExpanded = false; onPickDocument() })
                            }
                        }
                        OutlinedTextField(
                            colors = connectFieldColors(),
                            shape = MaterialTheme.shapes.small,
                            value = state.draft,
                            onValueChange = onDraftChanged,
                            placeholder = { Text(if (photoPreview == null && documentName == null) "Message" else "Add a caption") },
                            maxLines = if (compact) 1 else 4,
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        )
                        FilledIconButton(
                            onClick = { dismissKeyboard(); onSend() },
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            enabled = state.ready && !state.loading && !state.locating && !state.sending && !state.uploading &&
                                (state.draft.isNotBlank() || photoPreview != null || documentName != null),
                        ) {
                            Icon(painterResource(R.drawable.ic_connect_send), contentDescription = "Send message")
                        }
                    }
                }
            }
        }
    }
    enlargedImage?.let { bitmap ->
        Dialog(
            onDismissRequest = { enlargedImage = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Image(
                    bitmap.asImageBitmap(),
                    contentDescription = "Full-screen chat photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().clickable { enlargedImage = null },
                )
                IconButton(
                    onClick = { enlargedImage = null },
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                        .semantics { contentDescription = "Close photo" },
                ) { Text("×", color = Color.White, style = MaterialTheme.typography.headlineMedium) }
            }
        }
    }
}

private fun decodeCameraPhoto(file: File): Bitmap? {
    val bitmap = BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = 2 }
    ) ?: return null

    val rotation = runCatching {
        ExifInterface(file).rotationDegrees
    }.getOrDefault(0)

    if (rotation == 0) return bitmap

    return Bitmap.createBitmap(
        bitmap, 0, 0, bitmap.width, bitmap.height,
        Matrix().apply { postRotate(rotation.toFloat()) },
        true
    ).also { bitmap.recycle() }
}
