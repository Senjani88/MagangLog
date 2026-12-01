
package com.mahasiswa.maganglog

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale

class DashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvNama: TextView
    private lateinit var tvNim: TextView
    private lateinit var tvTotalJurnal: TextView
    private lateinit var tvHariIni: TextView
    private lateinit var tvMinggu: TextView



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        tvNama = findViewById(R.id.tvNamaMahasiswa)
        tvNim = findViewById(R.id.tvNimMahasiswa)
        tvTotalJurnal = findViewById(R.id.tvTotalJurnal)
        tvHariIni = findViewById(R.id.tvHariIni)
        tvMinggu = findViewById(R.id.tvMinggu)

        val tvLihatSemua = findViewById<TextView>(R.id.tvLihatSemua)
        val tvLihatSemuaRingkasan = findViewById<TextView>(R.id.tvLihatSemuaRingkasan)
        val cardTotalJurnal = findViewById<LinearLayout>(R.id.cardTotalJurnal)
        val cardHariIni = findViewById<LinearLayout>(R.id.cardHariIni)
        val cardMinggu = findViewById<LinearLayout>(R.id.cardMinggu)
        val btnNotification = findViewById<TextView>(R.id.btnNotification)

        setupBottomNavigation(R.id.navHome)

        // Kartu Total Jurnal -> buka seluruh daftar jurnal
        cardTotalJurnal.setOnClickListener {
            bukaDaftarJurnal()
        }

        // Kartu Hari Ini -> buka daftar jurnal hari ini
        cardHariIni.setOnClickListener {
            bukaDaftarJurnal(DaftarJurnalActivity.FILTER_HARI_INI)
        }

        // Kartu Minggu -> buka daftar jurnal minggu berjalan
        cardMinggu.setOnClickListener {
            bukaDaftarJurnal(DaftarJurnalActivity.FILTER_MINGGU_INI)
        }

        // Tombol lihat semua pada Ringkasan Aktivitas -> buka seluruh daftar jurnal
        tvLihatSemuaRingkasan.setOnClickListener {
            bukaDaftarJurnal()
        }

        // Tombol lihat semua pada Aktivitas Terbaru -> buka seluruh daftar jurnal
        tvLihatSemua.setOnClickListener {
            bukaDaftarJurnal()
        }

        // Tombol notifikasi -> buka halaman Riwayat Notifikasi
        btnNotification.setOnClickListener {
            startActivity(
                Intent(this, RiwayatNotifikasiActivity::class.java)
            )
        }
    }

    private fun bukaDaftarJurnal(filterPeriode: String? = null) {
        val intent = Intent(this, DaftarJurnalActivity::class.java)
        if (filterPeriode != null) {
            intent.putExtra(DaftarJurnalActivity.EXTRA_FILTER_PERIODE, filterPeriode)
        }
        startActivity(intent)
    }

    // Memperbarui data setiap kali Dashboard dibuka kembali
    override fun onResume() {
        super.onResume()

        if (!::auth.isInitialized) return

        val user = auth.currentUser

        if (user == null) {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
            finish()
            return
        }

        loadDashboardData(user.uid)
    }

    // Mengambil profil dan statistik jurnal
    private fun loadDashboardData(uid: String) {

        // Mengambil profil mahasiswa
        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {
                    val nama = document.getString("nama") ?: "Mahasiswa"
                    val nim = document.getString("nim") ?: "-"

                    tvNama.text = "Halo, $nama 👋"
                    tvNim.text = "NIM: $nim"
                } else {
                    tvNama.text = "Halo, Mahasiswa 👋"
                    tvNim.text = "NIM: -"
                }
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Gagal mengambil profil: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }

        // Mengambil seluruh jurnal untuk menghitung statistik
        db.collection("users")
            .document(uid)
            .collection("jurnal")
            .get()
            .addOnSuccessListener { result ->

                val daftarTanggal = result.documents.mapNotNull { document ->
                    document.getString("tanggal")?.let { tanggal ->
                        try {
                            LocalDate.parse(
                                tanggal,
                                DateTimeFormatter.ofPattern(
                                    "dd-MM-yyyy",
                                    Locale("id", "ID")
                                )
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                }

                val hariIni = LocalDate.now()

                val awalMinggu = hariIni.with(
                    java.time.temporal.TemporalAdjusters
                        .previousOrSame(DayOfWeek.MONDAY)
                )

                val akhirMinggu = awalMinggu.plusDays(6)

                val jumlahHariIni = daftarTanggal.count {
                    it == hariIni
                }

                val jumlahMinggu = daftarTanggal.count {
                    !it.isBefore(awalMinggu) &&
                            !it.isAfter(akhirMinggu)
                }

                tvTotalJurnal.text = result.size().toString()
                tvHariIni.text = jumlahHariIni.toString()
                tvMinggu.text = jumlahMinggu.toString()
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Gagal mengambil statistik: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
