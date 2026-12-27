package com.vinithreddybanda.statussaver

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.ui.DefaultTimeBar
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.Disposable
import com.vinithreddybanda.statussaver.data.MediaActions
import com.vinithreddybanda.statussaver.data.StatusMedia
import com.vinithreddybanda.statussaver.data.StatusRepository
import kotlinx.coroutines.launch

/**
 * A dedicated gallery window. The pager owns image pages; one Activity-owned Media3
 * player is attached only to the selected video page. No player surface participates
 * in Mochi's in-app navigation transition.
 */
@UnstableApi
class MediaViewerActivity : ComponentActivity() {
    private lateinit var pager: ViewPager2
    private lateinit var playerView: PlayerView
    private lateinit var adapter: MediaPagerAdapter
    private lateinit var backButton: ImageButton
    private lateinit var actionBar: LinearLayout
    private var player: ExoPlayer? = null
    private var items: List<StatusMedia> = emptyList()
    private var currentIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        WindowCompat.setDecorFitsSystemWindows(window, false)
        configureImmersiveMode(true)

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        pager = ViewPager2(this).apply {
            offscreenPageLimit = 1
            orientation = ViewPager2.ORIENTATION_HORIZONTAL
            setBackgroundColor(Color.BLACK)
        }
        adapter = MediaPagerAdapter(this) { toggleImageChrome() }
        pager.adapter = adapter

        playerView = PlayerView(this).apply {
            useController = true
            controllerShowTimeoutMs = 3_000
            setShutterBackgroundColor(Color.BLACK)
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }

        root.addView(pager, FrameLayout.LayoutParams(-1, -1))
        root.addView(playerView, FrameLayout.LayoutParams(-1, -1))

        backButton = iconButton("arrow-left", "Back") { finish() }
        actionBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = roundBackground(0x66000000)
            addView(iconButton("arrow-download", "Save", circularBackground = false) { saveCurrent() })
            addView(iconButton("chat", "Repost to WhatsApp", circularBackground = false) {
                shareCurrent(whatsappOnly = true)
            })
            addView(iconButton("share", "Share", circularBackground = false) { shareCurrent() })
        }

        root.addView(
            backButton,
            FrameLayout.LayoutParams(dp(44), dp(44), Gravity.TOP or Gravity.START).apply {
                topMargin = dp(20)
                marginStart = dp(16)
            },
        )
        root.addView(
            actionBar,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(54), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
                bottomMargin = dp(78)
            },
        )

        playerView.setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { visibility ->
            val visible = visibility == View.VISIBLE
            if (items.getOrNull(currentIndex)?.isVideo == true) {
                backButton.visibility = if (visible) View.VISIBLE else View.GONE
                actionBar.visibility = if (visible) View.VISIBLE else View.GONE
            }
        })
        playerView.findViewById<DefaultTimeBar>(androidx.media3.ui.R.id.exo_progress)
            ?.setScrubberColor(Color.TRANSPARENT)

        setContentView(root)

        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                currentIndex = position
                showCurrent()
            }
        })

        val selectedUri = intent.getStringExtra(EXTRA_MEDIA_URI)
        lifecycleScope.launch {
            items = StatusRepository(applicationContext).scan()
            if (items.isEmpty()) {
                Toast.makeText(this@MediaViewerActivity, "No statuses available", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            adapter.submit(items)
            currentIndex = items.indexOfFirst { it.uri.toString() == selectedUri }.coerceAtLeast(0)
            pager.setCurrentItem(currentIndex, false)
            showCurrent()
        }
    }

    override fun onStart() {
        super.onStart()
        attachSelectedVideo()
    }

    override fun onStop() {
        player?.pause()
        playerView.player = null
        super.onStop()
    }

    override fun onDestroy() {
        playerView.player = null
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun showCurrent() {
        val item = items.getOrNull(currentIndex) ?: return
        player?.pause()
        playerView.player = null
        if (item.isVideo) {
            playerView.visibility = View.VISIBLE
            backButton.visibility = View.VISIBLE
            actionBar.visibility = View.VISIBLE
            playerView.showController()
            attachSelectedVideo()
        } else {
            playerView.visibility = View.GONE
            backButton.visibility = View.VISIBLE
            actionBar.visibility = View.VISIBLE
        }
    }

    private fun attachSelectedVideo() {
        val item = items.getOrNull(currentIndex)?.takeIf { it.isVideo } ?: return
        if (isFinishing || isDestroyed || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        val active = player ?: ExoPlayer.Builder(this).build().also { created ->
            created.setAudioAttributes(AudioAttributes.DEFAULT, true)
            created.setHandleAudioBecomingNoisy(true)
            player = created
        }
        if (active.currentMediaItem?.mediaId != item.uri.toString()) {
            active.setMediaItem(
                MediaItem.Builder().setUri(item.uri).setMediaId(item.uri.toString()).build(),
            )
            active.prepare()
        }
        playerView.player = active
        active.playWhenReady = true
    }


    private fun configureImmersiveMode(hide: Boolean) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hide) controller.hide(WindowInsetsCompat.Type.systemBars())
        else controller.show(WindowInsetsCompat.Type.systemBars())
    }

    private fun toggleImageChrome() {
        if (items.getOrNull(currentIndex)?.isVideo == true) return
        val visible = actionBar.visibility != View.VISIBLE
        actionBar.visibility = if (visible) View.VISIBLE else View.GONE
        backButton.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun saveCurrent() {
        val item = items.getOrNull(currentIndex) ?: return
        runCatching { MediaActions.saveToGallery(this, item) }
            .onSuccess { Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(this, "Could not save status", Toast.LENGTH_SHORT).show() }
    }

    private fun shareCurrent(whatsappOnly: Boolean = false) {
        items.getOrNull(currentIndex)?.let { MediaActions.share(this, it, whatsappOnly) }
    }

    private fun iconButton(
        icon: String,
        description: String,
        circularBackground: Boolean = true,
        action: () -> Unit,
    ) = ImageButton(this).apply {
            contentDescription = description
            val drawableName = "ic_fluent_" + icon.replace('-', '_') + "_24_filled"
            val drawableId = resources.getIdentifier(drawableName, "drawable", packageName)
            if (drawableId != 0) setImageResource(drawableId)
            imageTintList = ColorStateList.valueOf(Color.WHITE)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = if (circularBackground) roundBackground(0x66000000) else null
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            }
        }

    private fun roundBackground(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(24).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private class MediaPagerAdapter(
        context: Context,
        private val onImageTap: () -> Unit,
    ) : RecyclerView.Adapter<MediaPageHolder>() {
        private val loader = ImageLoader(context)
        private val data = mutableListOf<StatusMedia>()

        fun submit(items: List<StatusMedia>) {
            data.clear()
            data.addAll(items)
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = data.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MediaPageHolder {
            val image = ImageView(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(-1, -1)
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundColor(Color.BLACK)
                setOnClickListener { onImageTap() }
            }
            return MediaPageHolder(image)
        }

        override fun onBindViewHolder(holder: MediaPageHolder, position: Int) {
            holder.request?.dispose()
            holder.request = null
            holder.image.setImageDrawable(null)
            val item = data[position]
            if (!item.isVideo) {
                val request = ImageRequest.Builder(holder.image.context)
                    .data(item.uri)
                    .target(holder.image)
                    .crossfade(false)
                    .build()
                holder.request = loader.enqueue(request)
            }
        }

        override fun onViewRecycled(holder: MediaPageHolder) {
            holder.request?.dispose()
            holder.request = null
            holder.image.setImageDrawable(null)
        }
    }

    private class MediaPageHolder(val image: ImageView) : RecyclerView.ViewHolder(image) {
        var request: Disposable? = null
    }

    companion object {
        private const val EXTRA_MEDIA_URI = "media_uri"

        fun intent(context: Context, mediaUri: String): Intent =
            Intent(context, MediaViewerActivity::class.java).putExtra(EXTRA_MEDIA_URI, mediaUri)
    }
}
