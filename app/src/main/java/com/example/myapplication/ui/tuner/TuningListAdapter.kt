package com.example.myapplication.ui.tuner

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.model.Tuning

class TuningListAdapter(
    private var items: List<Tuning>,
    private val onClick: (tuning: Tuning) -> Unit,
    private val onLongClick: (index: Int) -> Unit
) : RecyclerView.Adapter<TuningListAdapter.TuningViewHolder>() {

    inner class TuningViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.textViewItemTitle)
        private val subtitle: TextView = itemView.findViewById(R.id.textViewItemSubtitle)

        init {
            itemView.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onClick(items[pos])
            }
            itemView.setOnLongClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onLongClick(pos)
                true
            }
        }

        fun bind(item: Tuning) {
            title.text = "${item.instrument} — ${item.name}"
            subtitle.text = item.strings.joinToString(" ")
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TuningViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tuning, parent, false)
        return TuningViewHolder(view)
    }

    override fun onBindViewHolder(holder: TuningViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<Tuning>) {
        items = newItems
        notifyDataSetChanged()
    }
}
