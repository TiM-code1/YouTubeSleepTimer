package io.github.luigi.youtubesleeptimer

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.net.URL
import java.util.concurrent.Executors

class YouTuberAdapter(
    private val items: List<YouTuber>,
    private val onSelectionChanged: (List<YouTuber>) -> Unit
) : RecyclerView.Adapter<YouTuberAdapter.VH>() {

    private val executor = Executors.newFixedThreadPool(4)
    private val selected = mutableSetOf<Int>()

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val checkBox: CheckBox = view.findViewById(R.id.checkBox)
        val avatar: ImageView = view.findViewById(R.id.avatarImage)
        val name: TextView = view.findViewById(R.id.nameText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_youtuber, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.name.text = item.name
        holder.checkBox.setOnCheckedChangeListener(null)
        holder.checkBox.isChecked = selected.contains(position)
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) selected.add(position) else selected.remove(position)
            onSelectionChanged(selected.map { items[it] })
        }

        executor.execute {
            try {
                if (item.avatarUrl.isEmpty()) {
                    try {
                        val oembedUrl = "https://www.youtube.com/oembed?url=${java.net.URLEncoder.encode(item.channelUrl, "UTF-8")}&format=json"
                        val json = URL(oembedUrl).readText()
                        val thumbUrl = Regex("\"thumbnail_url\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1)
                        if (thumbUrl != null) item.avatarUrl = thumbUrl
                    } catch (_: Exception) {
                        try {
                            val page = URL(item.channelUrl).readText()
                            val ogImage = Regex("<meta\\s+property=\"og:image\"\\s+content=\"([^\"]+)\"").find(page)?.groupValues?.get(1)
                            if (ogImage != null) item.avatarUrl = ogImage
                        } catch (_: Exception) { }
                    }
                }
                if (item.avatarUrl.isNotEmpty()) {
                    val bmp = BitmapFactory.decodeStream(URL(item.avatarUrl).openStream())
                    holder.avatar.post {
                        holder.avatar.setImageBitmap(bmp)
                    }
                }
            } catch (_: Exception) { }
        }
    }

    override fun getItemCount() = items.size

    fun getSelected(): List<YouTuber> = selected.map { items[it] }
}