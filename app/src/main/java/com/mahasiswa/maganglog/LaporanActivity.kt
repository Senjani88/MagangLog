
package com.mahasiswa.maganglog

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class LaporanActivity : AppCompatActivity() {
    private lateinit var progressLaporan: android.widget.ProgressBar
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: LaporanAdapter

    private lateinit var tvTotal: TextView
    private lateinit var tvKosong: TextView
    private lateinit var tvMulai: TextView
    private lateinit var tvSelesai: TextView
    private lateinit var rvLaporan: RecyclerView

    private lateinit var pdfLauncher: ActivityResultLauncher<String>

    private var semuaJurnal = listOf<Jurnal>()
    private var jurnalTampil = listOf<Jurnal>()

    private var tanggalMulai: Calendar? = null
    private var tanggalSelesai: Calendar? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_laporan)

        setupBottomNavigation(R.id.navLaporan)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        tvTotal = findViewById(R.id.tvLaporanTotal)
        tvKosong = findViewById(R.id.tvLaporanKosong)
        progressLaporan = findViewById(R.id.progressLaporan)
        tvMulai = findViewById(R.id.tvTanggalMulai)
        tvSelesai = findViewById(R.id.tvTanggalSelesai)
        rvLaporan = findViewById(R.id.rvLaporan)

        adapter = LaporanAdapter()

        rvLaporan.layoutManager = LinearLayoutManager(this)
        rvLaporan.adapter = adapter

        // Pemilih lokasi penyimpanan PDF
        pdfLauncher = registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/pdf")
        ) { uri ->
            if (uri != null) {
                buatPdf(uri)
            }
        }

        findViewById<TextView>(R.id.tvKembaliLaporan)
            .setOnClickListener {
                finish()
            }

        tvMulai.setOnClickListener {
            pilihTanggal(true)
        }

        tvSelesai.setOnClickListener {
            pilihTanggal(false)
        }

        findViewById<Button>(R.id.btnFilterLaporan)
            .setOnClickListener {
                terapkanFilter()
            }

        findViewById<Button>(R.id.btnResetFilter)
            .setOnClickListener {
                tanggalMulai = null
                tanggalSelesai = null

                tvMulai.text = "Pilih tanggal mulai"
                tvSelesai.text = "Pilih tanggal selesai"

                tampilkanJurnal(semuaJurnal)
            }

        findViewById<Button>(R.id.btnEksporPdf)
            .setOnClickListener {
                if (jurnalTampil.isEmpty()) {
                    Toast.makeText(
                        this,
                        "Tidak ada jurnal untuk diekspor",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    pdfLauncher.launch("Laporan_Magang.pdf")
                }
            }

        ambilDataLaporan()
    }

    private fun pilihTanggal(isMulai: Boolean) {
        val sekarang = Calendar.getInstance()

        val dialog = DatePickerDialog(
            this,
            { _, year, month, day ->

                val tanggal = Calendar.getInstance()
                tanggal.set(year, month, day, 0, 0, 0)
                tanggal.set(Calendar.MILLISECOND, 0)

                if (isMulai) {
                    tanggalMulai = tanggal
                    tvMulai.text = formatTanggal(tanggal.time)
                } else {
                    tanggalSelesai = tanggal
                    tvSelesai.text = formatTanggal(tanggal.time)
                }
            },
            sekarang.get(Calendar.YEAR),
            sekarang.get(Calendar.MONTH),
            sekarang.get(Calendar.DAY_OF_MONTH)
        )

        dialog.show()
    }

    private fun formatTanggal(tanggal: Date): String {
        return SimpleDateFormat(
            "dd/MM/yyyy",
            Locale("id", "ID")
        ).format(tanggal)
    }

    private fun parseTanggal(value: String): Date? {
        val pola = listOf(
            "dd/MM/yyyy",
            "dd-MM-yyyy",
            "yyyy-MM-dd",
            "dd MMMM yyyy",
            "d MMMM yyyy"
        )

        for (pattern in pola) {
            try {
                val format = SimpleDateFormat(
                    pattern,
                    Locale("id", "ID")
                )
                format.isLenient = false

                val hasil = format.parse(value)
                if (hasil != null) return hasil

            } catch (_: Exception) {
                // Coba pola tanggal berikutnya
            }
        }

        return null
    }

    private fun ambilDataLaporan() {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        // Tampilkan loading
        progressLaporan.visibility = View.VISIBLE
        tvKosong.visibility = View.GONE
        rvLaporan.visibility = View.GONE

        db.collection("users")
            .document(uid)
            .collection("jurnal")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->

                semuaJurnal = result.documents.map { document ->
                    Jurnal(
                        id = document.id,
                        tanggal = document.getString("tanggal") ?: "",
                        jamMulai = document.getString("jamMulai") ?: "",
                        jamSelesai = document.getString("jamSelesai") ?: "",
                        judul = document.getString("judul") ?: "",
                        deskripsi = document.getString("deskripsi") ?: ""
                    )
                }

                progressLaporan.visibility = View.GONE
                tampilkanJurnal(semuaJurnal)
            }
            .addOnFailureListener { error ->

                progressLaporan.visibility = View.GONE
                rvLaporan.visibility = View.GONE
                tvKosong.visibility = View.VISIBLE
                tvKosong.text = "Gagal mengambil laporan. Periksa koneksi internet."

                Toast.makeText(
                    this,
                    "Gagal mengambil laporan: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun terapkanFilter() {

        val mulai = tanggalMulai
        val selesai = tanggalSelesai

        if (mulai != null && selesai != null &&
            mulai.timeInMillis > selesai.timeInMillis
        ) {
            Toast.makeText(
                this,
                "Tanggal mulai tidak boleh melebihi tanggal selesai",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val hasil = semuaJurnal.filter { jurnal ->

            val tanggal = parseTanggal(jurnal.tanggal)
                ?: return@filter false

            val kalender = Calendar.getInstance()
            kalender.time = tanggal
            kalender.set(Calendar.HOUR_OF_DAY, 0)
            kalender.set(Calendar.MINUTE, 0)
            kalender.set(Calendar.SECOND, 0)
            kalender.set(Calendar.MILLISECOND, 0)

            val waktu = kalender.timeInMillis

            val cocokMulai = mulai == null ||
                    waktu >= mulai.timeInMillis

            val cocokSelesai = selesai == null ||
                    waktu <= selesai.timeInMillis

            cocokMulai && cocokSelesai
        }

        tampilkanJurnal(hasil)
    }

    private fun tampilkanJurnal(data: List<Jurnal>) {
        jurnalTampil = data
        adapter.setData(data)

        tvTotal.text = data.size.toString()

        tvKosong.visibility =
            if (data.isEmpty()) View.VISIBLE else View.GONE

        rvLaporan.visibility =
            if (data.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun buatPdf(uri: Uri) {

        val dokumen = PdfDocument()

        val paint = Paint().apply {
            textSize = 11f
            color = android.graphics.Color.BLACK
            isAntiAlias = true
        }

        val paintTebal = Paint(paint).apply {
            typeface = Typeface.create(
                Typeface.DEFAULT,
                Typeface.BOLD
            )
        }

        val lebarHalaman = 595
        val tinggiHalaman = 842
        val batasKanan = 550f

        var nomorHalaman = 1
        var posisiY = 50f
        var halaman: PdfDocument.Page? = null
        var kanvas: Canvas? = null

        fun halamanBaru() {
            val info = PdfDocument.PageInfo.Builder(
                lebarHalaman,
                tinggiHalaman,
                nomorHalaman
            ).create()

            halaman = dokumen.startPage(info)
            kanvas = halaman!!.canvas
            posisiY = 50f
        }

        fun tulisBaris(teks: String, tebal: Boolean = false) {

            val jenisPaint = if (tebal) paintTebal else paint
            val kata = teks.split(" ")
            var baris = ""

            for (item in kata) {
                val percobaan = if (baris.isEmpty()) {
                    item
                } else {
                    "$baris $item"
                }

                if (jenisPaint.measureText(percobaan) > batasKanan - 45f) {
                    if (posisiY > 790f) {
                        dokumen.finishPage(halaman!!)
                        nomorHalaman++
                        halamanBaru()
                    }

                    kanvas!!.drawText(
                        baris,
                        45f,
                        posisiY,
                        jenisPaint
                    )

                    posisiY += 18f
                    baris = item
                } else {
                    baris = percobaan
                }
            }

            if (posisiY > 790f) {
                dokumen.finishPage(halaman!!)
                nomorHalaman++
                halamanBaru()
            }

            kanvas!!.drawText(
                baris,
                45f,
                posisiY,
                jenisPaint
            )

            posisiY += 18f
        }

        try {
            halamanBaru()

            tulisBaris("LAPORAN AKTIVITAS MAGANG", true)
            tulisBaris("Tanggal cetak: ${formatTanggal(Date())}")
            tulisBaris("Total jurnal: ${jurnalTampil.size}")
            tulisBaris("")

            for ((index, jurnal) in jurnalTampil.withIndex()) {

                tulisBaris("${index + 1}. ${jurnal.judul}", true)
                tulisBaris("Tanggal: ${jurnal.tanggal}")
                tulisBaris(
                    "Waktu: ${jurnal.jamMulai} - ${jurnal.jamSelesai}"
                )
                tulisBaris("Deskripsi:")

                val paragraf = jurnal.deskripsi
                    .replace("\n", " ")

                tulisBaris(paragraf)
                tulisBaris("")
            }

            dokumen.finishPage(halaman!!)

            contentResolver.openOutputStream(uri)?.use { output ->
                dokumen.writeTo(output)
            } ?: throw Exception("File tidak dapat disimpan")

            Toast.makeText(
                this,
                "Laporan PDF berhasil disimpan",
                Toast.LENGTH_LONG
            ).show()

        } catch (error: Exception) {

            Toast.makeText(
                this,
                "Gagal membuat PDF: ${error.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()

        } finally {
            dokumen.close()
        }
    }
}
