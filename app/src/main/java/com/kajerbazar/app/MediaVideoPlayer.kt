package com.kajerbazar.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

/**
 * Keeps playback exclusive across every feed/profile video card.
 * A video starts only after the user presses Play in the player controls.
 */
private object ActiveMediaVideoPlayer {
    @Volatile private var activePlayer: ExoPlayer? = null

    @Synchronized
    fun onStarted(player: ExoPlayer) {
        if (activePlayer !== player) {
            activePlayer?.pause()
            activePlayer = player
        }
    }

    @Synchronized
    fun onReleased(player: ExoPlayer) {
        if (activePlayer === player) activePlayer = null
    }
}

@Composable
fun MediaVideoPlayer(videoUrl: String) {
    val context = LocalContext.current
    var retry by remember(videoUrl) { mutableIntStateOf(0) }
    var playbackError by remember(videoUrl) { mutableStateOf(false) }

    if (videoUrl.isBlank()) {
        Text("ভিডিওর লিংক পাওয়া যায়নি। ফিড রিফ্রেশ করে আবার চেষ্টা করুন。",
            color = MaterialTheme.colorScheme.error)
        return
    }

    val player = remember(videoUrl, retry) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    playbackError = true
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) ActiveMediaVideoPlayer.onStarted(this@apply)
                }
            })
            prepare()
            // Manual playback: do not start merely because a card entered the feed.
            playWhenReady = false
        }
    }
    DisposableEffect(player) {
        onDispose {
            ActiveMediaVideoPlayer.onReleased(player)
            player.release()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply {
                this.player = player
                useController = true
            } },
            update = { it.player = player },
            modifier = Modifier.fillMaxWidth().height(240.dp)
        )
        if (playbackError) {
            Text("এই ভিডিওটি চালানো যাচ্ছে না। ভিডিওর ফাইল বা ইন্টারনেট সংযোগ পরীক্ষা করুন।",
                color = MaterialTheme.colorScheme.error)
            Button(onClick = {
                playbackError = false
                retry++
            }) { Text("আবার চেষ্টা করুন") }
        }
    }
}
