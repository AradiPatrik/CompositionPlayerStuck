package com.cardinalblue.compositionplayerstuck

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.DefaultGainProvider
import androidx.media3.common.audio.GainProcessor
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.CompositionPlayer
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.ui.PlayerView
import com.cardinalblue.compositionplayerstuck.ui.theme.CompositionPlayerStuckTheme
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionPlayerStuckTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Main(
                        modifier = Modifier
                            .padding(innerPadding)
                            .fillMaxSize()
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class, ExperimentalApi::class)
@SuppressLint("RestrictedApi")
@Composable
fun Main(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val mediaItem1Uri = remember { Assets.uri("1.mp4") }
    val mediaItem2Uri = remember { Assets.uri("2.mov") }
    val food1Uri = remember { Assets.uri("food1.mp4") }
    val hotpotUri = remember { Assets.uri("hotpot.mp4") }
    val audioUri = remember { Assets.uri("audio.mp3") }

    val mediaItem1Duration = remember(mediaItem1Uri) {
        requireNotNull(getDurationOfUri(context, mediaItem1Uri)) { "Unable to read duration for $mediaItem1Uri" }
    }
    val mediaItem2Duration = remember(mediaItem2Uri) {
        requireNotNull(getDurationOfUri(context, mediaItem2Uri)) { "Unable to read duration for $mediaItem2Uri" }
    }
    val food1Duration = remember(food1Uri) {
        requireNotNull(getDurationOfUri(context, food1Uri)) { "Unable to read duration for $food1Uri" }
    }
    val hotpotDuration = remember(hotpotUri) {
        requireNotNull(getDurationOfUri(context, hotpotUri)) { "Unable to read duration for $hotpotUri" }
    }
    val audioDuration = remember(audioUri) {
        requireNotNull(getDurationOfUri(context, audioUri)) { "Unable to read duration for $audioUri" }
    }

    val minTrimDuration = 2.seconds

    var trims by remember {
        mutableStateOf(
            VideoTrims(
                item1 = TrimRange(1.seconds, 3.seconds),
                item2 = TrimRange(1.seconds, 3.seconds),
                food1 = TrimRange(1.seconds, 3.seconds),
                hotpot = TrimRange(1.seconds, 3.seconds),
            )
        )
    }

    val player = remember { CompositionPlayer.Builder(context).build().apply { playWhenReady = true } }

    DisposableEffect(player, trims) {
        val composition = buildComposition(
            mediaItem1Uri = mediaItem1Uri,
            mediaItem2Uri = mediaItem2Uri,
            food1Uri = food1Uri,
            hotpotUri = hotpotUri,
            audioUri = audioUri,
            mediaItem1Duration = mediaItem1Duration,
            mediaItem2Duration = mediaItem2Duration,
            food1Duration = food1Duration,
            hotpotDuration = hotpotDuration,
            trims = trims,
            audioDuration = audioDuration,
        )
        player.setComposition(composition)
        player.prepare()
        onDispose { }
    }

    var isPlaying by remember { mutableStateOf(player.isPlaying) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying_: Boolean) {
                isPlaying = isPlaying_
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    Column(modifier = modifier) {
        Box(modifier = Modifier.weight(1f)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = {
                    PlayerView(it).apply {
                        this.player = player
                        setEnableComposeSurfaceSyncWorkaround(true)
                    }
                }
            )
        }

        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = { player.seekTo(0) }) {
                Text("Seek to start")
            }
            Button(
                onClick = {
                    trims = VideoTrims(
                        item1 = randomTrimRange(mediaItem1Duration, minTrimDuration),
                        item2 = randomTrimRange(mediaItem2Duration, minTrimDuration),
                        food1 = randomTrimRange(food1Duration, minTrimDuration),
                        hotpot = randomTrimRange(hotpotDuration, minTrimDuration),
                    )
                    player.seekTo(0)
                }
            ) {
                Text("Apply random trims")
            }
            Button(
                onClick = {
                    if (player.isPlaying) {
                        player.pause()
                    } else {
                        player.play()
                    }
                }
            ) {
                Text(if (isPlaying) "Pause" else "Play")
            }
        }
    }
}

private data class TrimRange(
    val start: Duration,
    val end: Duration,
) {
    val duration: Duration get() = end - start
}

private data class VideoTrims(
    val item1: TrimRange,
    val item2: TrimRange,
    val food1: TrimRange,
    val hotpot: TrimRange,
)

private fun randomTrimRange(totalDuration: Duration, minTrimDuration: Duration): TrimRange {
    require(totalDuration.isFinite()) { "Expected finite duration, got $totalDuration" }
    require(minTrimDuration > Duration.ZERO) { "minTrimDuration must be > 0" }

    val totalMs = totalDuration.inWholeMilliseconds
    val minMs = minTrimDuration.inWholeMilliseconds
    require(totalMs >= minMs) { "Media item too short ($totalDuration) for min trim ($minTrimDuration)" }

    val maxStartMs = (totalMs - minMs).toInt()
    val startMs = if (maxStartMs == 0) 0 else Random.nextInt(0, maxStartMs + 1)
    val remainingAfterStartMs = (totalMs - startMs).toInt()
    val lengthMs = if (remainingAfterStartMs == minMs.toInt()) {
        minMs.toInt()
    } else {
        Random.nextInt(minMs.toInt(), remainingAfterStartMs + 1)
    }

    val start = startMs.toLong().milliseconds
    val end = (startMs + lengthMs).toLong().milliseconds
    return TrimRange(start = start, end = end)
}

@OptIn(UnstableApi::class)
private fun buildComposition(
    mediaItem1Uri: Uri,
    mediaItem2Uri: Uri,
    food1Uri: Uri,
    hotpotUri: Uri,
    audioUri: Uri,
    mediaItem1Duration: Duration,
    mediaItem2Duration: Duration,
    food1Duration: Duration,
    hotpotDuration: Duration,
    trims: VideoTrims,
    audioDuration: Duration,
): Composition {
    val mediaItem1 = MediaItem.Builder()
        .setUri(mediaItem1Uri)
        .setClippingConfiguration(createClippingConfigFromDuration(start = trims.item1.start, end = trims.item1.end))
        .build()

    val mediaItem2 = MediaItem.Builder()
        .setUri(mediaItem2Uri)
        .setClippingConfiguration(createClippingConfigFromDuration(start = trims.item2.start, end = trims.item2.end))
        .build()

    val food1MediaItem = MediaItem.Builder()
        .setUri(food1Uri)
        .setClippingConfiguration(createClippingConfigFromDuration(start = trims.food1.start, end = trims.food1.end))
        .build()

    val hotpotMediaItem = MediaItem.Builder()
        .setUri(hotpotUri)
        .setClippingConfiguration(createClippingConfigFromDuration(start = trims.hotpot.start, end = trims.hotpot.end))
        .build()

    val editedMediaItem1 = EditedMediaItem.Builder(mediaItem1)
        .setDurationUs(mediaItem1Duration.inWholeMicroseconds)
        .setEffects(Effects(emptyList(), emptyList()))
        .setRemoveAudio(true)
        .build()

    val editedMediaItem2 = EditedMediaItem.Builder(mediaItem2)
        .setDurationUs(mediaItem2Duration.inWholeMicroseconds)
        .setEffects(Effects(emptyList(), emptyList()))
        .setRemoveAudio(true)
        .build()

    val editedFood1Item = EditedMediaItem.Builder(food1MediaItem)
        .setDurationUs(food1Duration.inWholeMicroseconds)
        .setEffects(Effects(emptyList(), emptyList()))
        .setRemoveAudio(true)
        .build()

    val editedHotpotItem = EditedMediaItem.Builder(hotpotMediaItem)
        .setDurationUs(hotpotDuration.inWholeMicroseconds)
        .setEffects(Effects(emptyList(), emptyList()))
        .setRemoveAudio(true)
        .build()

    val videoSequence = EditedMediaItemSequence.Builder(
        editedMediaItem1,
        editedMediaItem2,
        editedFood1Item,
        editedHotpotItem
    ).build()

    val compositionDuration = trims.item1.duration + trims.item2.duration + trims.food1.duration + trims.hotpot.duration
    val audioTimelineDuration = minOf(audioDuration, compositionDuration)

    val audioMediaItem = MediaItem.Builder()
        .setUri(audioUri)
        .setClippingConfiguration(
            createClippingConfigFromDuration(
                start = Duration.ZERO,
                end = audioTimelineDuration,
            )
        )
        .build()

    val editedAudioItem = EditedMediaItem.Builder(audioMediaItem)
        .setDurationUs(audioDuration.inWholeMicroseconds)
        .setEffects(Effects(emptyList(), emptyList()))
        .setRemoveVideo(true)
        .build()

    val audioSequence = EditedMediaItemSequence.Builder(editedAudioItem).build()
    return Composition.Builder(videoSequence, audioSequence).build()
}

@OptIn(UnstableApi::class)
fun createVolumeFadeOutEffect(audioDuration: Duration): AudioProcessor = GainProcessor(
    DefaultGainProvider.Builder(
        1f
    ).addFadeAt(
        (30.seconds + audioDuration - 5.seconds).inWholeMicroseconds, 5.seconds.inWholeMicroseconds,
        DefaultGainProvider.FADE_OUT_LINEAR
    ).build()
)

fun createClippingConfigFromDuration(
    start: Duration = Duration.ZERO,
    end: Duration = Duration.INFINITE,
): MediaItem.ClippingConfiguration {
    return MediaItem.ClippingConfiguration.Builder()
        .setStartPositionMs(start.inWholeMilliseconds)
        .setEndPositionMs(end.inWholeMilliseconds)
        .build()
}

object Assets {
    fun uri(assetName: String): Uri = "file:///android_asset/$assetName".toUri()
}


fun getDurationOfUri(context: Context, uri: Uri): Duration? {
    val retriever = MediaMetadataRetriever()
    return try {
        val uriString = uri.toString()
        if (uriString.startsWith("file:///android_asset/")) {
            val assetPath = uri.path?.removePrefix("/android_asset/") ?: return null
            // Use AssetFileDescriptor to set data source for assets.
            context.assets.openFd(assetPath).use { afd ->
                retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
        } else {
            // Fallback for non-asset URIs if ever used.
            retriever.setDataSource(context, uri)
        }

        val durationMsStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?: return null
        val durationMs = durationMsStr.toLongOrNull() ?: return null
        durationMs.milliseconds
    } catch (e: Exception) {
        null
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}
