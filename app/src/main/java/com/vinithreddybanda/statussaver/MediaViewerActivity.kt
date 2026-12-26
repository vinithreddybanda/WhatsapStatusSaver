package com.vinithreddybanda.statussaver

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.Disposable
import com.vinithreddybanda.statussaver.data.MediaActions
import com.vinithreddybanda.statussaver.data.StatusMedia
import com.vinithreddybanda.statussaver.data.StatusRepository
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * A dedicated gallery window. The pager owns image pages; one Activity-owned Media3
 * player is attached only to the selected video page. No player surface participates
 * in Mochi's in-app navigation transition.
 */
class MediaViewerActivity : ComponentActivity() {
    private lateinit var pager: ViewPager2
    private lateinit var playerView: PlayerView
    private lateinit var titleView: TextView
    private lateinit var counterView: TextView
    private lateinit var adapter: MediaPagerAdapter
    private var player: ExoPlayer? = null
    private var items: List<StatusMedia> = emptyList()
    private var currentIndex = 0
    private var controlsVisible = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setImmersive(true)

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        pager = ViewPager2(this).apply {
            offscreenPageLimit = 1
            orientation = ViewPager2.ORIENTATION_HORIZONTAL
            setBackgroundColor(Color.BLACK)
        }
        adapter = MediaPagerAdapter(this)
        pager.adapter = adapter

        playerView = PlayerView(this).apply {
            useController = false
            setShutterBackgroundColor(Color.BLACK)
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }

        root.addView(pager, FrameLayout.LayoutParams(-1, -1))
        root.addView(playerView, FrameLayout.LayoutParams(-1, -1))

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(16), dp(12))
            background = verticalScrim(top = true)
        }
        val back = actionButton("‹") { finish() }
        titleView = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(dp(12), 0, dp(8), 0)
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
        }
        val save = actionButton("☆") { saveCurrent() }
        val info = actionButton("ⓘ") { showInfo() }
        top.addView(back)
        top.addView(titleView)
        top.addView(save)
        top.addView(info)
        root.addView(top, FrameLayout.LayoutParams(-1, dp(80), Gravity.TOP))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(14), dp(16), dp(24))
            background = verticalScrim(top = false)
        }
        bottom.addView(textAction("Save") { saveCurrent() })
        bottom.addView(textAction("WhatsApp") { shareCurrent(whatsappOnly = true) })
        bottom.addView(textAction("Share") { shareCurrent() })
        root.addView(bottom, FrameLayout.LayoutParams(-1, dp(88), Gravity.BOTTOM))

        pager.setOnClickListener { toggleControls() }
        playerView.setOnClickListener { toggleControls() }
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
        titleView.text = item.name
        player?.pause()
        playerView.player = null
        if (item.isVideo) {
            playerView.visibility = View.VISIBLE
            attachSelectedVideo()
        } else {
            playerView.visibility = View.GONE
        }
    }

    private fun attachSelectedVideo() {
        val item = items.getOrNull(currentIndex)?.takeIf { it.isVideo } ?: return
        if (isFinishing || isDestroyed) return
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

    private fun toggleControls() {
        controlsVisible = !controlsVisible
        val root = (pager.parent as? ViewGroup) ?: return
        // Top and bottom overlays are the last two root children.
        root.getChildAt(root.childCount - 2).visibility = if (controlsVisible) View.VISIBLE else View.GONE
        root.getChildAt(root.childCount - 1).visibility = if (controlsVisible) View.VISIBLE else View.GONE
        setImmersive(!controlsVisible)
    }

    private fun setImmersive(hide: Boolean) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hide) controller.hide(WindowInsetsCompat.Type.systemBars())
        else controller.show(WindowInsetsCompat.Type.systemBars())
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

    private fun showInfo() {
        val item = items.getOrNull(currentIndex) ?: return
        AlertDialog.Builder(this)
            .setTitle(item.name)
            .setMessage(
                listOf(
                    DateFormat.getDateTimeInstance().format(Date(item.modifiedAt)),
                    android.text.format.Formatter.formatFileSize(this, item.size),
                    item.mimeType,
                ).joinToString("\n"),
            )
            .setPositiveButton("Done", null)
            .show()
    }

    private fun actionButton(glyph: String, action: () -> Unit) = TextView(this).apply {
        text = glyph
        textSize = 25f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        background = roundBackground(0x55333333)
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
    }

    private fun textAction(label: String, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 13f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        background = roundBackground(0x55333333)
        setPadding(dp(18), 0, dp(18), 0)
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)).apply {
            marginStart = dp(6)
            marginEnd = dp(6)
        }
    }

    private fun roundBackground(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(24).toFloat()
    }

    private fun verticalScrim(top: Boolean) = GradientDrawable(
        if (top) GradientDrawable.Orientation.TOP_BOTTOM else GradientDrawable.Orientation.BOTTOM_TOP,
        intArrayOf(0xCC000000.toInt(), Color.TRANSPARENT),
    )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private class MediaPagerAdapter(context: Context) : RecyclerView.Adapter<MediaPageHolder>() {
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
