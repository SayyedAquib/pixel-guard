package com.pixelguard.applock.ui.logs

import android.graphics.BitmapFactory
import com.pixelguard.applock.BuildConfig
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import com.pixelguard.applock.ui.theme.PixelExpressiveShapes
import com.pixelguard.applock.ui.theme.PixelGuardIcons
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.nonInteractiveScrollbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.pixelguard.applock.R
import com.pixelguard.applock.data.model.IntruderRecord
import com.pixelguard.applock.ui.main.MainViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IntruderLogsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val intruders by viewModel.intruderRecords.collectAsState()
    var selectedRecordForPreview by remember { mutableStateOf<IntruderRecord?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.intruders_title),
                        style = MaterialTheme.typography.headlineMediumEmphasized
                    )
                },
                subtitle = {
                    Text(
                        text = if (intruders.isEmpty()) "No unauthorized attempts" else "${intruders.size} attempt(s) logged",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (intruders.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(painter = PixelGuardIcons.Outlined.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                actions = {
                    if (intruders.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearAllConfirm = true },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(painter = PixelGuardIcons.Outlined.DeleteSweep, contentDescription = stringResource(R.string.intruders_clear_all))
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { padding ->
        if (intruders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(PixelExpressiveShapes.shieldSoftBurstShape())
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = PixelGuardIcons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.intruders_empty_title),
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.intruders_empty_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val scrollIndicatorState = listState.scrollIndicatorState
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .let { base ->
                        if (scrollIndicatorState != null) {
                            base.nonInteractiveScrollbar(
                                state = scrollIndicatorState,
                                orientation = Orientation.Vertical
                            )
                        } else {
                            base
                        }
                    },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                itemsIndexed(intruders, key = { _, record -> record.id }) { index, record ->
                    IntruderRecordCard(
                        record = record,
                        index = index,
                        totalCount = intruders.size,
                        onClick = { selectedRecordForPreview = record },
                        onDelete = { viewModel.deleteIntruderRecord(record.id) }
                    )
                }
            }
        }
    }

    // Photo Preview Dialog with Pinch-to-Zoom, HorizontalFloatingToolbar & Incident Metadata
    selectedRecordForPreview?.let { record ->
        val (bitmap, isDecoding) = rememberDecryptedBitmapState(record.photoPath, maxDimension = 1080)

        AlertDialog(
            onDismissRequest = { selectedRecordForPreview = null },
            title = {
                Text(
                    text = "Attempted: ${record.targetAppName}",
                    style = MaterialTheme.typography.titleLargeEmphasized
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (bitmap != null) {
                        var scale by remember { mutableStateOf(1f) }
                        var offset by remember { mutableStateOf(Offset.Zero) }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(MaterialTheme.shapes.large)
                                .background(MaterialTheme.colorScheme.surface)
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        scale = (scale * zoom).coerceIn(1f, 3.5f)
                                        if (scale > 1f) {
                                            offset += pan
                                        } else {
                                            offset = Offset.Zero
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Intruder photo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offset.x
                                        translationY = offset.y
                                    },
                                contentScale = ContentScale.Fit
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        HorizontalFloatingToolbar(
                            expanded = true
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    scale = (scale - 0.5f).coerceAtLeast(1f)
                                    if (scale == 1f) offset = Offset.Zero
                                },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(painter = PixelGuardIcons.Outlined.ZoomOut, contentDescription = "Zoom out")
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            FilledTonalIconButton(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(painter = PixelGuardIcons.Outlined.FitScreen, contentDescription = "Reset zoom")
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            FilledTonalIconButton(
                                onClick = { scale = (scale + 0.5f).coerceAtMost(3.5f) },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(painter = PixelGuardIcons.Outlined.ZoomIn, contentDescription = "Zoom in")
                            }
                        }
                    } else if (isDecoding) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(MaterialTheme.shapes.large)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            ContainedLoadingIndicator(polygons = PixelExpressiveShapes.LoadingPolygons)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(MaterialTheme.shapes.large)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(painter = PixelGuardIcons.Outlined.NoPhotography, contentDescription = null)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Incident Metadata Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = PixelGuardIcons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Unauthorized Attempt",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (bitmap != null) {
                            Row(
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.ZoomIn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Pinch to zoom",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val locale = LocalLocale.current.platformLocale
                    val formattedDate = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm:ss a", locale)
                        .format(Date(record.timestamp))

                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedRecordForPreview = null },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.common_close))
                }
            }
        )
    }

    // Clear All Confirmation Dialog
    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text(stringResource(R.string.intruders_clear_confirm_title), style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text(stringResource(R.string.intruders_clear_confirm_desc)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllIntruders()
                        showClearAllConfirm = false
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.intruders_clear_confirm_btn))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAllConfirm = false },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IntruderRecordCard(
    record: IntruderRecord,
    index: Int,
    totalCount: Int,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val (bitmap, _) = rememberDecryptedBitmapState(record.photoPath)
    val locale = LocalLocale.current.platformLocale
    val dateStr = SimpleDateFormat("MMM d, hh:mm a", locale).format(Date(record.timestamp))

    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.shapes(),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(MaterialTheme.shapes.small),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painter = PixelGuardIcons.Outlined.NoPhotography, contentDescription = null)
                }
            }
        },
        supportingContent = {
            Text(
                text = dateStr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDelete,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        painter = PixelGuardIcons.Outlined.Delete,
                        contentDescription = stringResource(R.string.common_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    ) {
        Text(
            text = "Attempted: ${record.targetAppName}",
            style = MaterialTheme.typography.titleSmallEmphasized
        )
    }
}

private val intruderBitmapCache = android.util.LruCache<String, android.graphics.Bitmap>(30)

private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val height = options.outHeight
    val width = options.outWidth
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}

private fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int): android.graphics.Bitmap? {
    val options = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    options.inSampleSize = calculateInSampleSize(options, maxDim, maxDim)
    options.inJustDecodeBounds = false
    options.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}

@Composable
fun rememberDecryptedBitmapState(photoPath: String, maxDimension: Int = 400): Pair<android.graphics.Bitmap?, Boolean> {
    val cacheKey = "$photoPath:$maxDimension"
    var bitmap by remember(cacheKey) { mutableStateOf(intruderBitmapCache.get(cacheKey)) }
    var isDecoding by remember(cacheKey) { mutableStateOf(bitmap == null && photoPath.isNotBlank()) }
    LaunchedEffect(cacheKey) {
        if (bitmap != null) {
            isDecoding = false
            return@LaunchedEffect
        }
        val decodedResult = withContext(Dispatchers.IO) {
            try {
                val file = File(photoPath)
                if (file.exists()) {
                    val bytes = file.readBytes()
                    val decryptedBytes = try {
                        if (photoPath.endsWith(".enc")) {
                            com.pixelguard.applock.AppLockApplication.instance.cryptoManager.decryptFromFileBytes(bytes)
                        } else {
                            bytes
                        }
                    } catch (_: Throwable) {
                        bytes
                    }
                    decodeSampledBitmap(decryptedBytes, maxDimension)?.also { decoded ->
                        intruderBitmapCache.put(cacheKey, decoded)
                    }
                } else {
                    null
                }
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) android.util.Log.e("IntruderLogsScreen", "Failed to decode photo: ${e.message}")
                null
            }
        }
        bitmap = decodedResult
        isDecoding = false
    }
    return bitmap to isDecoding
}

