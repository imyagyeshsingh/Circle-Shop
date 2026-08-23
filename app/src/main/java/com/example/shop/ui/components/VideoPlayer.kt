package com.example.shop.ui.components

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

/**
 * A pool to reuse ExoPlayer instances, reducing initialization overhead.
 * ExoPlayers are heavy objects; reusing them prevents lag during pager swiping.
 */
@UnstableApi
class ExoPlayerPool(context: Context) {
    private val appContext = context.applicationContext
    private val pool = mutableListOf<ExoPlayer>()
    private val maxPoolSize = 3

    fun acquire(): ExoPlayer {
        return if (pool.isNotEmpty()) {
            pool.removeAt(pool.size - 1)
        } else {
            createPlayer()
        }
    }

    private fun createPlayer(): ExoPlayer {
        val player = ExoPlayer.Builder(appContext).build()
        // Optimize for fast initialization and audio handling
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        return player
    }

    fun release(player: ExoPlayer) {
        player.playWhenReady = false
        player.stop()
        player.clearMediaItems()
        player.clearVideoSurface()
        
        if (pool.size < maxPoolSize) {
            pool.add(player)
        } else {
            player.release()
        }
    }

    fun releaseAll() {
        pool.forEach { it.release() }
        pool.clear()
    }
}

/**
 * CompositionLocal to provide an ExoPlayerPool to VideoPlayer components.
 */
@UnstableApi
val LocalVideoPlayerPool = staticCompositionLocalOf<ExoPlayerPool?> { null }

@UnstableApi
@Composable
fun VideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false
) {
    val context = LocalContext.current
    val pool = LocalVideoPlayerPool.current
    
    // Acquire a player from the pool to avoid expensive Builder.build() calls.
    val exoPlayer = remember {
        pool?.acquire() ?: ExoPlayer.Builder(context).build()
    }

    // Prepare media source. This happens for preloaded items in the pager,
    // ensuring they are ready to play instantly when swiped into view.
    LaunchedEffect(videoUrl) {
        exoPlayer.setMediaItem(MediaItem.fromUri(videoUrl))
        exoPlayer.prepare()
    }

    // Play/pause based on visibility in the pager.
    LaunchedEffect(isPlaying) {
        exoPlayer.playWhenReady = isPlaying
    }

    // Lifecycle management: return the player to the pool on disposal.
    DisposableEffect(exoPlayer) {
        onDispose {
            if (pool != null) {
                pool.release(exoPlayer)
            } else {
                exoPlayer.release()
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
                setShowNextButton(false)
                setShowPreviousButton(false)
            }
        },
        update = { playerView ->
            if (playerView.player != exoPlayer) {
                playerView.player = exoPlayer
            }
        },
        onRelease = { playerView ->
            playerView.player = null
        },
        modifier = modifier
    )
}
