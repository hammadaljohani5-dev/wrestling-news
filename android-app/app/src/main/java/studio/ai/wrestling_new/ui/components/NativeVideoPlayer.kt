package studio.ai.wrestling_new.ui.components

import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import studio.ai.wrestling_new.data.ClipType
import studio.ai.wrestling_new.data.extractYouTubeThumbnail
import studio.ai.wrestling_new.data.extractYouTubeWatchUrl
import studio.ai.wrestling_new.data.resolveMediaUrl
import studio.ai.wrestling_new.ui.theme.CrimsonAccent

@OptIn(UnstableApi::class)
@Composable
fun PostMediaBlock(
    clipUrl: String,
    clipTypeRaw: String,
    title: String,
    modifier: Modifier = Modifier
) {
    val clipType = ClipType.fromWire(clipTypeRaw)
    if (clipUrl.isBlank() || clipType == ClipType.NONE) return

    val resolvedUrl = remember(clipUrl) { resolveMediaUrl(clipUrl) }
    val context = LocalContext.current
    val mediaShape = RoundedCornerShape(14.dp)
    val frameBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)

    when (clipType) {
        ClipType.IMAGE -> {
            AsyncImage(
                model = resolvedUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(mediaShape)
                    .border(1.dp, frameBorder, mediaShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }

        ClipType.YOUTUBE -> {
            val thumb = remember(resolvedUrl) { extractYouTubeThumbnail(resolvedUrl) }
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(mediaShape)
                    .border(1.dp, frameBorder, mediaShape)
                    .background(Color.Black)
                    .clickable {
                        val watchUrl = extractYouTubeWatchUrl(resolvedUrl)
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl)))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (thumb != null) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.55f)
                                )
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = CrimsonAccent,
                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                    modifier = Modifier.size(58.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "تشغيل على يوتيوب",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Text(
                    text = "YouTube",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        ClipType.UPLOADED, ClipType.DIRECT_VIDEO -> {
            var playRequested by remember(resolvedUrl) { mutableStateOf(false) }
            if (!playRequested) {
                Box(
                    modifier = modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(mediaShape)
                        .border(1.dp, frameBorder, mediaShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF141720), Color(0xFF0D0F14))
                            )
                        )
                        .clickable { playRequested = true },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CrimsonAccent,
                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "تشغيل اللقطة",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = "اضغط لتشغيل اللقطة",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    )
                }
            } else {
                val player = remember(resolvedUrl) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(resolvedUrl))
                        prepare()
                        playWhenReady = true
                    }
                }
                DisposableEffect(player) {
                    onDispose {
                        player.release()
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            this.player = player
                            useController = true
                        }
                    },
                    modifier = modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(mediaShape)
                        .border(1.dp, frameBorder, mediaShape)
                )
            }
        }

        ClipType.NONE -> Unit
    }
}
