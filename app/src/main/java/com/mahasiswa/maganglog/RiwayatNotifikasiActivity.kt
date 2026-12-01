package com.mahasiswa.maganglog

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class RiwayatNotifikasiActivity : AppCompatActivity() {

    private lateinit var adapter: NotifikasiAdapter
    private lateinit var rvNotifikasi: RecyclerView
    private lateinit var layoutKosong: LinearLayout
    private lateinit var tvRingkasan: TextView
    private lateinit var tvTandaiSemua: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_riwayat_notifikasi)

        rvNotifikasi = findViewById(R.id.rvRiwayatNotifikasi)
        layoutKosong = findViewById(R.id.layoutNotifikasiKosong)
        tvRingkasan = findViewById(R.id.tvRingkasanNotifikasi)
        tvTandaiSemua = findViewById(R.id.tvTandaiSemuaDibaca)

        findViewById<TextView>(R.id.tvKembaliNotifikasi).setOnClickListener {
            finish()
        }

        adapter = NotifikasiAdapter { item ->
            if (!item.sudahDibaca) {
                NotificationHelper.tandaiDibaca(this, item.id)
                muatRiwayat()
            }
        }

        rvNotifikasi.layoutManager = LinearLayoutManager(this)
        rvNotifikasi.adapter = adapter

        tvTandaiSemua.setOnClickListener {
            NotificationHelper.tandaiSemuaDibaca(this)
            muatRiwayat()
        }
    }

    override fun onResume() {
        super.onResume()
        muatRiwayat()
    }

    private fun muatRiwayat() {
        val daftar = NotificationHelper.ambilRiwayat(this)
        adapter.setData(daftar)

        val belumDibaca = daftar.count { !it.sudahDibaca }

        if (daftar.isEmpty()) {
            rvNotifikasi.visibility = View.GONE
            layoutKosong.visibility = View.VISIBLE
            tvTandaiSemua.visibility = View.GONE
            tvRingkasan.text = "0 notifikasi"
        } else {
            rvNotifikasi.visibility = View.VISIBLE
            layoutKosong.visibility = View.GONE
            tvTandaiSemua.visibility = if (belumDibaca > 0) View.VISIBLE else View.GONE
            tvRingkasan.text = if (belumDibaca > 0) {
                "$belumDibaca belum dibaca • ${daftar.size} total"
            } else {
                "Semua sudah dibaca (${daftar.size})"
            }
        }
    }
}
