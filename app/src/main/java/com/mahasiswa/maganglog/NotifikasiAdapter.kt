package com.mahasiswa.maganglog

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

class NotifikasiAdapter(
    private val onItemClick: (RiwayatNotifikasi) -> Unit
) : RecyclerView.Adapter<NotifikasiAdapter.NotifikasiViewHolder>() {

    private val daftarNotifikasi = mutableListOf<RiwayatNotifikasi>()

    class NotifikasiViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val cardNotif: MaterialCardView = itemView.findViewById(R.id.cardItemNotifikasi)
        val dotBelumDibaca: View = itemView.findViewById(R.id.viewDotBelumDibaca)
        val judul: TextView = itemView.findViewById(R.id.tvNotifJudul)
        val pesan: TextView = itemView.findViewById(R.id.tvNotifPesan)
        val tanggalWaktu: TextView = itemView.findViewById(R.id.tvNotifTanggalWaktu)
        val status: TextView = itemView.findViewById(R.id.tvNotifStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotifikasiViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notifikasi, parent, false)
        return NotifikasiViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotifikasiViewHolder, position: Int) {
        val item = daftarNotifikasi[position]
        val context = holder.itemView.context

        holder.judul.text = item.judul
        holder.pesan.text = item.pesan
        holder.tanggalWaktu.text = "${item.tanggal} • ${item.waktu}"

        if (item.sudahDibaca) {
            holder.dotBelumDibaca.visibility = View.GONE
            holder.status.text = "Sudah dibaca"
            holder.status.setTextColor(ContextCompat.getColor(context, R.color.text_subtle))
            holder.status.setBackgroundResource(R.drawable.bg_status_notifikasi_dibaca)
            holder.cardNotif.strokeColor = ContextCompat.getColor(context, R.color.border_light)
        } else {
            holder.dotBelumDibaca.visibility = View.VISIBLE
            holder.status.text = "Belum dibaca"
            holder.status.setTextColor(ContextCompat.getColor(context, R.color.primary_blue))
            holder.status.setBackgroundResource(R.drawable.bg_status_notifikasi_baru)
            holder.cardNotif.strokeColor = ContextCompat.getColor(context, R.color.brand_accent_border)
        }

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    override fun getItemCount(): Int = daftarNotifikasi.size

    fun setData(data: List<RiwayatNotifikasi>) {
        daftarNotifikasi.clear()
        daftarNotifikasi.addAll(data)
        notifyDataSetChanged()
    }
}
