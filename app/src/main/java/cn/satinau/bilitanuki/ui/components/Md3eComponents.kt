package cn.satinau.bilitanuki.ui.components

import android.app.RemoteInput
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.*
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.input.RemoteInputIntentHelper
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import cn.satinau.bilitanuki.R
import cn.satinau.bilitanuki.compat.WearRemoteInputCompatActivity
import cn.satinau.bilitanuki.model.VideoCard

private val VideoCoverShape = RoundedCornerShape(10.dp)

/**
 * 统一规范化 B 站图片地址（处理 // 协议相对路径与 http:// 明文链接）
 */
fun normalizeBiliImageUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return ""
    return when {
        trimmed.startsWith("//") -> "https:$trimmed"
        trimmed.startsWith("http://") -> "https://${trimmed.removePrefix("http://")}"
        else -> trimmed
    }
}

private fun canAppendBfsWebpSuffix(normalizedUrl: String): Boolean {
    return normalizedUrl.contains("hdslb.com") &&
        normalizedUrl.contains("/bfs/") &&
        !normalizedUrl.contains("@") &&
        !normalizedUrl.contains("?") &&
        !normalizedUrl.contains("noface") &&
        !normalizedUrl.endsWith(".gif", ignoreCase = true) &&
        !normalizedUrl.endsWith(".webp", ignoreCase = true)
}

/**
 * 为 B 站 hdslb.com BFS 封面追加 WebP 缩略图后缀，避免手表下载/解码 1080P 原图
 */
fun toWearThumbUrl(rawUrl: String, widthPx: Int = 160, heightPx: Int = 108): String {
    val normalized = normalizeBiliImageUrl(rawUrl)
    if (normalized.isEmpty() || !canAppendBfsWebpSuffix(normalized)) return normalized
    return "$normalized@${widthPx}w_${heightPx}h_1c.webp"
}

/**
 * 为用户头像生成手表端轻量高清正方形缩略图地址，兼容默认头像 noface 与静态域名
 */
fun toWearAvatarUrl(rawUrl: String, sizePx: Int = 96): String {
    val normalized = normalizeBiliImageUrl(rawUrl)
    if (normalized.isEmpty() || !canAppendBfsWebpSuffix(normalized)) return normalized
    return "$normalized@${sizePx}w_${sizePx}h_1c.webp"
}

/**
 * 全站通用圆形用户头像组件：自带首字/默认图标占位底色，确保所有用户头像稳定正常显示
 */
@Composable
fun BiliUserAvatar(
    avatarUrl: String,
    name: String = "",
    size: Dp = 32.dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val targetPx = remember(density, size) {
        with(density) { size.roundToPx() }.coerceAtLeast(80)
    }
    val resolvedUrl = remember(avatarUrl, targetPx) {
        toWearAvatarUrl(avatarUrl, targetPx)
    }
    val imageRequest = remember(context, resolvedUrl, targetPx) {
        if (resolvedUrl.isBlank()) {
            null
        } else {
            ImageRequest.Builder(context)
                .data(resolvedUrl)
                .size(targetPx, targetPx)
                .build()
        }
    }

    val boxModifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        val initial = name.trim().firstOrNull()?.toString().orEmpty()
        if (initial.isNotEmpty()) {
            Text(
                text = initial,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        } else {
            Icon(
                imageVector = BiliIcons.Person,
                contentDescription = null,
                modifier = Modifier.size(size * 0.6f),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = name.ifBlank { "用户头像" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * B 站官方用户等级铭牌（Lv0-Lv6 及硬核会员 Lv6 闪电）
 */
@Composable
fun BiliLevelBadge(
    level: Int,
    isSeniorMember: Boolean = false,
    height: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    val resId = when {
        isSeniorMember -> R.drawable.level_h
        level <= 0 -> R.drawable.level_0
        level == 1 -> R.drawable.level_1
        level == 2 -> R.drawable.level_2
        level == 3 -> R.drawable.level_3
        level == 4 -> R.drawable.level_4
        level == 5 -> R.drawable.level_5
        else -> R.drawable.level_6
    }
    val width = if (isSeniorMember) height * 1.96f else height * 1.56f
    Image(
        painter = painterResource(id = resId),
        contentDescription = if (isSeniorMember) "Lv6硬核会员" else "Lv$level",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(width = width, height = height)
    )
}

/**
 * 全站通用全屏查看大图弹窗：支持双指缩放、拖动、双击复位与多图切换
 */
@Composable
fun BiliImageViewerDialog(
    imageUrls: List<String>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit
) {
    if (imageUrls.isEmpty()) return
    var currentIndex by remember(imageUrls, initialIndex) {
        mutableIntStateOf(initialIndex.coerceIn(0, imageUrls.lastIndex))
    }
    var scale by remember(currentIndex) { mutableFloatStateOf(1f) }
    var offset by remember(currentIndex) { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(currentIndex) {
                    detectTapGestures(
                        onTap = { onDismiss() },
                        onDoubleTap = {
                            if (scale > 1.05f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.2f
                            }
                        }
                    )
                }
                .pointerInput(currentIndex) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale <= 1.05f) {
                            Offset.Zero
                        } else {
                            Offset(offset.x + pan.x, offset.y + pan.y)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = normalizeBiliImageUrl(imageUrls[currentIndex]),
                contentDescription = "查看大图",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            if (imageUrls.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xAA000000))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "‹",
                        fontSize = 16.sp,
                        color = if (currentIndex > 0) Color.White else Color.Gray,
                        modifier = Modifier
                            .clickable(enabled = currentIndex > 0) { currentIndex-- }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Text(
                        text = "${currentIndex + 1}/${imageUrls.size}",
                        fontSize = 11.sp,
                        color = Color.White
                    )
                    Text(
                        text = "›",
                        fontSize = 16.sp,
                        color = if (currentIndex < imageUrls.lastIndex) Color.White else Color.Gray,
                        modifier = Modifier
                            .clickable(enabled = currentIndex < imageUrls.lastIndex) { currentIndex++ }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * 标准 Wear OS MD3E 滚动页面容器：
 * 集成 ScreenScaffold + TransformingLazyColumn + SurfaceTransformation + 可选底部贴边 EdgeButton
 */
@Composable
fun BiliListScreen(
    title: String,
    edgeButtonText: String? = null,
    onEdgeButtonClick: (() -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val coroutineScope = rememberCoroutineScope()
    val latestOnLoadMore by rememberUpdatedState(onLoadMore)
    val lifecycleOwner = LocalLifecycleOwner.current

    // 修复从二级页面返回后 TransformingLazyColumn 可见项初始小尺寸：在 ON_RESUME 时同帧整数像素滚动-复位以触发重测
    suspend fun refreshTransformsImmediate() {
        suspend fun nudgeOnce() {
            val moved = columnState.scrollBy(2f)
            if (moved != 0f) {
                columnState.scrollBy(-moved)
            } else {
                val back = columnState.scrollBy(-2f)
                if (back != 0f) columnState.scrollBy(-back)
            }
        }
        withFrameNanos {}
        nudgeOnce()
        withFrameNanos {}
        nudgeOnce()
    }

    DisposableEffect(lifecycleOwner, columnState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                coroutineScope.launch { refreshTransformsImmediate() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 接近列表底部 3 项内自动触发无感加载
    LaunchedEffect(columnState) {
        snapshotFlow {
            val info = columnState.layoutInfo
            val lastVisible = info.visibleItems.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 3
        }
            .distinctUntilChanged()
            .collect { nearBottom ->
                if (nearBottom) latestOnLoadMore?.invoke()
            }
    }

    val layoutDirection = LocalLayoutDirection.current
    val listBody: @Composable (PaddingValues) -> Unit = { contentPadding ->
        val resolvedPadding = if (edgeButtonText == null || onEdgeButtonClick == null) {
            PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection),
                top = contentPadding.calculateTopPadding(),
                end = contentPadding.calculateEndPadding(layoutDirection),
                bottom = contentPadding.calculateBottomPadding() + 36.dp
            )
        } else {
            contentPadding
        }
        TransformingLazyColumn(
            state = columnState,
            contentPadding = resolvedPadding,
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "bili_list_header", contentType = "header") {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    transformation = remember(this, transformationSpec) {
                        SurfaceTransformation(transformationSpec)
                    }
                ) {
                    Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            content(transformationSpec)
        }
    }

    if (edgeButtonText != null && onEdgeButtonClick != null) {
        ScreenScaffold(
            scrollState = columnState,
            edgeButton = {
                EdgeButton(
                    onClick = onEdgeButtonClick,
                    modifier = Modifier.scrollable(
                        state = columnState,
                        orientation = Orientation.Vertical,
                        reverseDirection = true,
                        overscrollEffect = rememberOverscrollEffect()
                    )
                ) {
                    Text(edgeButtonText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        ) { contentPadding ->
            listBody(contentPadding)
        }
    } else {
        ScreenScaffold(scrollState = columnState) { contentPadding ->
            listBody(contentPadding)
        }
    }
}

/**
 * MD3E 视频卡片（自动响应表盘边缘缩放与形变动画）
 */
@Composable
fun TransformingLazyColumnItemScope.VideoMd3eCard(
    video: VideoCard,
    transformationSpec: TransformationSpec,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val surfaceTransformation = remember(transformationSpec) { SurfaceTransformation(transformationSpec) }
    val context = LocalContext.current
    val density = LocalDensity.current
    val wPx = remember(density) { with(density) { 56.dp.roundToPx() } }
    val hPx = remember(density) { with(density) { 38.dp.roundToPx() } }
    val imageRequest = remember(context, video.coverUrl, wPx, hPx) {
        if (video.coverUrl.isBlank()) {
            null
        } else {
            ImageRequest.Builder(context)
                .data(toWearThumbUrl(video.coverUrl, wPx.coerceAtLeast(160), hPx.coerceAtLeast(108)))
                .size(wPx, hPx)
                .build()
        }
    }
    val subtitle = remember(video.upName, video.viewText) {
        buildString {
            if (video.upName.isNotBlank()) append(video.upName)
            if (video.viewText.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(video.viewText)
            }
        }
    }

    Card(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec),
        transformation = surfaceTransformation
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 56.dp, height = 38.dp)
                        .clip(VideoCoverShape)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun WearLoadingBox(message: String = "加载中...") {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun WearErrorBox(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = onRetry) {
                Icon(BiliIcons.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("重试")
            }
        }
    }
}

/**
 * 调用 Wear OS 5+ 原生 RemoteInput（语音/手写/全键盘输入），供搜索、评论、发动态、私信、Cookie 登录使用
 */
@Composable
fun WearRemoteInputButton(
    label: String,
    promptHint: String,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation? = null,
    onResult: (String) -> Unit
) {
    val context = LocalContext.current
    val key = "wear_text_input"
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data: Intent = result.data ?: return@rememberLauncherForActivityResult
        val bundle = RemoteInput.getResultsFromIntent(data)
        val input = bundle?.getCharSequence(key)?.toString()?.trim()
        if (!input.isNullOrEmpty()) onResult(input)
    }

    Button(
        onClick = {
            val remoteInputs = listOf(
                RemoteInput.Builder(key)
                    .setLabel(promptHint)
                    .build()
            )
            val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
            RemoteInputIntentHelper.putRemoteInputsExtra(intent, remoteInputs)
            launcher.launch(WearRemoteInputCompatActivity.resolveOrFallback(context, intent))
        },
        modifier = modifier,
        transformation = transformation,
        icon = { Icon(BiliIcons.Edit, contentDescription = null) },
        label = { Text(label) }
    )
}

/**
 * Material 3 Expressive 风格胶囊刻度竖条滑块：左右两段圆角胶囊轨道 + 轨道圆点刻度 + 居中竖条滑块。
 */
@Composable
fun Md3eExpressiveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    val activeDotColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f)
    val inactiveDotColor = activeColor.copy(alpha = 0.75f)
    val latestOnValueChange by rememberUpdatedState(onValueChange)

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    fun snapAndEmit(rawFraction: Float) {
        val clamped = rawFraction.coerceIn(0f, 1f)
        val snapped = if (steps > 0) {
            val totalIntervals = steps + 1
            kotlin.math.round(clamped * totalIntervals) / totalIntervals.toFloat()
        } else {
            clamped
        }
        latestOnValueChange(valueRange.start + snapped * span)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(valueRange, steps) {
                detectTapGestures { offset ->
                    snapAndEmit(offset.x / size.width.coerceAtLeast(1).toFloat())
                }
            }
            .pointerInput(valueRange, steps) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    snapAndEmit(change.position.x / size.width.coerceAtLeast(1).toFloat())
                }
            }
    ) {
        val trackHeight = 14.dp.toPx()
        val trackRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        val trackTop = (size.height - trackHeight) / 2f
        val thumbWidth = 4.dp.toPx()
        val thumbHeight = 30.dp.toPx()
        val thumbGap = 4.dp.toPx()

        val usableWidth = (size.width - thumbWidth).coerceAtLeast(1f)
        val thumbCenterX = thumbWidth / 2f + usableWidth * fraction

        val leftTrackEnd = (thumbCenterX - thumbWidth / 2f - thumbGap).coerceAtLeast(0f)
        if (leftTrackEnd > 2f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, trackTop),
                size = Size(leftTrackEnd, trackHeight),
                cornerRadius = trackRadius
            )
        }

        val rightTrackStart = (thumbCenterX + thumbWidth / 2f + thumbGap).coerceAtMost(size.width)
        val rightTrackWidth = (size.width - rightTrackStart).coerceAtLeast(0f)
        if (rightTrackWidth > 2f) {
            drawRoundRect(
                color = inactiveTrackColor,
                topLeft = Offset(rightTrackStart, trackTop),
                size = Size(rightTrackWidth, trackHeight),
                cornerRadius = trackRadius
            )
        }

        val dotRadius = 2.dp.toPx()
        val dotCount = if (steps > 0) steps + 2 else 11
        val dotMargin = trackHeight / 2f
        val dotSpan = (size.width - dotMargin * 2f).coerceAtLeast(1f)
        for (i in 0 until dotCount) {
            val dotX = dotMargin + dotSpan * (i.toFloat() / (dotCount - 1).coerceAtLeast(1))
            val inLeftTrack = dotX < leftTrackEnd - dotRadius
            val inRightTrack = dotX > rightTrackStart + dotRadius
            if (inLeftTrack || inRightTrack) {
                drawCircle(
                    color = if (inLeftTrack) activeDotColor else inactiveDotColor,
                    radius = dotRadius,
                    center = Offset(dotX, size.height / 2f)
                )
            }
        }

        val thumbTop = (size.height - thumbHeight) / 2f
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(thumbCenterX - thumbWidth / 2f, thumbTop),
            size = Size(thumbWidth, thumbHeight),
            cornerRadius = CornerRadius(thumbWidth / 2f, thumbWidth / 2f)
        )
    }
}
