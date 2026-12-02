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
 * Coordinates every feed/profile player in this process.
 * A player's play request pauses all other registered players immediately,
 * before waiting for playback to become active.
 */
private object ActiveMediaVideoPlayer {
    private val players = linkedSetOf<ExoPlayer>()

    @Synchronized
    fun register(player: ExoPlayer) {
        players.add(player)
    }

    @Synchronized
    fun requestPlayback(player: ExoPlayer) {
        // Pause every other player that has been asked to play, including
        // players still buffering. Checking only isPlaying can let two
        // buffering videos start together a moment later.
        players.toList().forEach { other ->
            if (other !== player && other.playWhenReady) other.pause()
        }
    }

    @Synchronized
    fun release(player: ExoPlayer) {
        players.remove(player)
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

                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    if (playWhenReady) ActiveMediaVideoPlayer.requestPlayback(this@apply)
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) ActiveMediaVideoPlayer.requestPlayback(this@apply)
                }
            })
            prepare()
            // Never autoplay when a card enters the feed or profile.
            playWhenReady = false
        }
    }

    DisposableEffect(player) {
        ActiveMediaVideoPlayer.register(player)
        onDispose {
            ActiveMediaVideoPlayer.release(player)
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
