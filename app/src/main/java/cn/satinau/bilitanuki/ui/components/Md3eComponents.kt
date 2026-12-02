package cn.satinau.bilitanuki.ui.components

import android.app.RemoteInput
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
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
import cn.satinau.bilitanuki.model.VideoCard

private val VideoCoverShape = RoundedCornerShape(10.dp)

/**
 * 为 B 站 hdslb.com CDN 封面追加 WebP 缩略图后缀，避免手表下载/解码 1080P 原图
 */
fun toWearThumbUrl(rawUrl: String, widthPx: Int = 160, heightPx: Int = 108): String {
    if (rawUrl.isBlank()) return rawUrl
    val normalized = if (rawUrl.startsWith("http://")) rawUrl.replaceFirst("http://", "https://") else rawUrl
    if (!normalized.contains("hdslb.com") || normalized.contains("@")) return normalized
    return "$normalized@${widthPx}w_${heightPx}h_1c.webp"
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
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    val listBody: @Composable (PaddingValues) -> Unit = { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding,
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
                Icon(Icons.Rounded.Refresh, contentDescription = null)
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
            launcher.launch(intent)
        },
        modifier = modifier,
        transformation = transformation,
        icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
        label = { Text(label) }
    )
}
