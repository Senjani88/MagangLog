
package com.mahasiswa.maganglog

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class Jurnal(
    val id: String = "",
    val tanggal: String = "",
    val jamMulai: String = "",
    val jamSelesai: String = "",
    val judul: String = "",
    val deskripsi: String = ""
)

class JurnalAdapter(
    private val onItemClick: (Jurnal) -> Unit
) : RecyclerView.Adapter<JurnalAdapter.JurnalViewHolder>() {

    private val daftarJurnal = mutableListOf<Jurnal>()

    class JurnalViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tanggal: TextView =
            itemView.findViewById(R.id.tvItemTanggal)

        val judul: TextView =
            itemView.findViewById(R.id.tvItemJudul)

        val jam: TextView =
            itemView.findViewById(R.id.tvItemJam)

        val deskripsi: TextView =
            itemView.findViewById(R.id.tvItemDeskripsi)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): JurnalViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_jurnal, parent, false)

        return JurnalViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: JurnalViewHolder,
        position: Int
    ) {
        val jurnal = daftarJurnal[position]

        holder.tanggal.text = jurnal.tanggal
        holder.judul.text = jurnal.judul
        holder.jam.text =
            "${jurnal.jamMulai} - ${jurnal.jamSelesai}"
        holder.deskripsi.text = jurnal.deskripsi

        holder.itemView.setOnClickListener {
            onItemClick(jurnal)
        }
    }

    override fun getItemCount(): Int {
        return daftarJurnal.size
    }

    fun setData(data: List<Jurnal>) {
        daftarJurnal.clear()
        daftarJurnal.addAll(data)
        notifyDataSetChanged()
    }
}
