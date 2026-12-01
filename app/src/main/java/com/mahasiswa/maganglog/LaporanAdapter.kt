
package com.mahasiswa.maganglog

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class LaporanAdapter :
    RecyclerView.Adapter<LaporanAdapter.LaporanViewHolder>() {

    private val daftarLaporan = mutableListOf<Jurnal>()

    class LaporanViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tanggal: TextView =
            itemView.findViewById(R.id.tvLaporanTanggal)

        val judul: TextView =
            itemView.findViewById(R.id.tvLaporanJudul)

        val jam: TextView =
            itemView.findViewById(R.id.tvLaporanJam)

        val deskripsi: TextView =
            itemView.findViewById(R.id.tvLaporanDeskripsi)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): LaporanViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_laporan, parent, false)

        return LaporanViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: LaporanViewHolder,
        position: Int
    ) {
        val jurnal = daftarLaporan[position]

        holder.tanggal.text = jurnal.tanggal
        holder.judul.text = jurnal.judul
        holder.jam.text =
            "${jurnal.jamMulai} - ${jurnal.jamSelesai}"
        holder.deskripsi.text = jurnal.deskripsi
    }

    override fun getItemCount(): Int {
        return daftarLaporan.size
    }

    fun setData(data: List<Jurnal>) {
        daftarLaporan.clear()
        daftarLaporan.addAll(data)
        notifyDataSetChanged()
    }
}
