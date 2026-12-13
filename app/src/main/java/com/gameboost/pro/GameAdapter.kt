package com.gameboost.pro
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
class GameAdapter(private val games: List<GameInfo>, private val onClick: (GameInfo) -> Unit)
    : RecyclerView.Adapter<GameAdapter.VH>() {
    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.imgGame)
        val name: TextView = v.findViewById(R.id.tvGameName)
    }
    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_game, p, false))
    override fun onBindViewHolder(h: VH, i: Int) {
        val g = games[i]
        h.name.text = g.name
        if (g.icon != null) h.icon.setImageDrawable(g.icon)
        else h.icon.setImageResource(R.drawable.user_icon)
        h.itemView.setOnClickListener { onClick(g) }
    }
    override fun getItemCount() = games.size
}
