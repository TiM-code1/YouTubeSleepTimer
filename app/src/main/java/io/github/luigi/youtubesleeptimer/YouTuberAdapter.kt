package io.github.luigi.youtubesleeptimer

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class YouTuberAdapter(
    private val items: List<YouTuber>,
    private val onSelectionChanged: (List<YouTuber>) -> Unit
) : RecyclerView.Adapter<YouTuberAdapter.VH>() {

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
        holder.avatar.setImageResource(item.avatarResId)
        holder.checkBox.setOnCheckedChangeListener(null)
        holder.checkBox.isChecked = selected.contains(position)
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) selected.add(position) else selected.remove(position)
            onSelectionChanged(selected.map { items[it] })
        }
    }

    override fun getItemCount() = items.size

    fun getSelected(): List<YouTuber> = selected.map { items[it] }
}