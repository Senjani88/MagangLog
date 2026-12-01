
package com.mahasiswa.maganglog

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

class DaftarJurnalActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_FILTER_PERIODE = "filter_periode"
        const val FILTER_SEMUA = "semua"
        const val FILTER_HARI_INI = "hari_ini"
        const val FILTER_MINGGU_INI = "minggu_ini"
    }

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: JurnalAdapter

    private lateinit var rvDaftarJurnal: RecyclerView
    private lateinit var tvJumlahJurnal: TextView
    private lateinit var tvJurnalKosong: TextView
    private lateinit var progressJurnal: ProgressBar
    private lateinit var etCariJurnal: EditText

    private lateinit var detailLauncher: ActivityResultLauncher<Intent>

    private var semuaJurnal: List<Jurnal> = emptyList()
    private var filterPeriode: String = FILTER_SEMUA

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_daftar_jurnal)

        filterPeriode = intent.getStringExtra(EXTRA_FILTER_PERIODE) ?: FILTER_SEMUA

        setupBottomNavigation(R.id.navJurnal)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        rvDaftarJurnal = findViewById(R.id.rvDaftarJurnal)
        tvJumlahJurnal = findViewById(R.id.tvJumlahJurnal)
        tvJurnalKosong = findViewById(R.id.tvJurnalKosong)
        progressJurnal = findViewById(R.id.progressJurnal)
        etCariJurnal = findViewById(R.id.etCariJurnal)

        val tvKembali = findViewById<TextView>(R.id.tvKembaliDaftar)

        detailLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val data = result.data
                val id = data?.getStringExtra("deletedId") ?: ""

                if (id.isNotEmpty()) {

                    loadJurnal()

                    val tanggal = data?.getStringExtra("tanggal") ?: ""
                    val jamMulai = data?.getStringExtra("jamMulai") ?: ""
                    val jamSelesai = data?.getStringExtra("jamSelesai") ?: ""
                    val judul = data?.getStringExtra("judul") ?: ""
                    val deskripsi = data?.getStringExtra("deskripsi") ?: ""
                    val fotoPath = data?.getStringExtra("fotoPath") ?: ""

                    val uid = auth.currentUser?.uid
                        ?: return@registerForActivityResult

                    val docRef = db.collection("users")
                        .document(uid)
                        .collection("jurnal")
                        .document(id)

                    Snackbar.make(
                        findViewById(android.R.id.content),
                        "Jurnal dihapus",
                        Snackbar.LENGTH_LONG
                    )
                        .setAction("UNDO") {

                            val dataKembali = hashMapOf<String, Any>(
                                "tanggal" to tanggal,
                                "jamMulai" to jamMulai,
                                "jamSelesai" to jamSelesai,
                                "judul" to judul,
                                "deskripsi" to deskripsi,
                                "createdAt" to FieldValue.serverTimestamp()
                            )

                            if (fotoPath.isNotEmpty()) {
                                dataKembali["fotoPath"] = fotoPath
                            }

                            docRef.set(dataKembali)
                                .addOnSuccessListener {
                                    Toast.makeText(
                                        this,
                                        "Jurnal berhasil dikembalikan",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    loadJurnal()
                                }
                                .addOnFailureListener {
                                    Toast.makeText(
                                        this,
                                        "Gagal mengembalikan jurnal",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        }
                        .setDuration(5000)
                        .show()
                }
            }
        }

        adapter = JurnalAdapter { jurnal ->

            val intent = Intent(
                this,
                DetailJurnalActivity::class.java
            )

            intent.putExtra("id", jurnal.id)
            intent.putExtra("tanggal", jurnal.tanggal)
            intent.putExtra("jamMulai", jurnal.jamMulai)
            intent.putExtra("jamSelesai", jurnal.jamSelesai)
            intent.putExtra("judul", jurnal.judul)
            intent.putExtra("deskripsi", jurnal.deskripsi)

            detailLauncher.launch(intent)
        }

        rvDaftarJurnal.layoutManager = LinearLayoutManager(this)
        rvDaftarJurnal.adapter = adapter

        tvKembali.setOnClickListener {
            finish()
        }

        etCariJurnal.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                filterJurnal(s.toString())
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        val user = auth.currentUser

        if (user == null) {
            Toast.makeText(
                this,
                "Silakan login kembali",
                Toast.LENGTH_SHORT
            ).show()

            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
    }

    // Memuat ulang data setiap halaman jurnal kembali aktif
    override fun onResume() {
        super.onResume()
        loadJurnal()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        filterPeriode = intent.getStringExtra(EXTRA_FILTER_PERIODE) ?: FILTER_SEMUA
        filterJurnal(etCariJurnal.text.toString())
    }

    private fun loadJurnal() {

        val user = auth.currentUser ?: return

        progressJurnal.visibility = View.VISIBLE
        tvJurnalKosong.visibility = View.GONE

        db.collection("users")
            .document(user.uid)
            .collection("jurnal")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->

                progressJurnal.visibility = View.GONE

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

                filterJurnal(etCariJurnal.text.toString())
            }
            .addOnFailureListener { error ->

                progressJurnal.visibility = View.GONE

                Toast.makeText(
                    this,
                    "Gagal mengambil jurnal: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun parseTanggalJurnal(tanggal: String): LocalDate? {
        return try {
            LocalDate.parse(
                tanggal.trim(),
                DateTimeFormatter.ofPattern(
                    "dd-MM-yyyy",
                    Locale("id", "ID")
                )
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun filterJurnal(kataKunci: String) {

        val hariIni = LocalDate.now()
        val awalMinggu = hariIni.with(
            TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
        )
        val akhirMinggu = awalMinggu.plusDays(6)

        val jurnalPeriode = when (filterPeriode) {
            FILTER_HARI_INI -> semuaJurnal.filter { jurnal ->
                parseTanggalJurnal(jurnal.tanggal) == hariIni
            }

            FILTER_MINGGU_INI -> semuaJurnal.filter { jurnal ->
                val tanggal = parseTanggalJurnal(jurnal.tanggal)
                tanggal != null &&
                        !tanggal.isBefore(awalMinggu) &&
                        !tanggal.isAfter(akhirMinggu)
            }

            else -> semuaJurnal
        }

        val hasilFilter = jurnalPeriode.filter { jurnal ->

            jurnal.judul.contains(kataKunci, ignoreCase = true) ||
                    jurnal.deskripsi.contains(kataKunci, ignoreCase = true)
        }

        adapter.setData(hasilFilter)

        tvJumlahJurnal.text = when (filterPeriode) {
            FILTER_HARI_INI ->
                if (kataKunci.isBlank()) {
                    "Hari Ini: ${jurnalPeriode.size} jurnal"
                } else {
                    "Menampilkan ${hasilFilter.size} dari ${jurnalPeriode.size} jurnal hari ini"
                }

            FILTER_MINGGU_INI ->
                if (kataKunci.isBlank()) {
                    "Minggu Ini: ${jurnalPeriode.size} jurnal"
                } else {
                    "Menampilkan ${hasilFilter.size} dari ${jurnalPeriode.size} jurnal minggu ini"
                }

            else ->
                if (kataKunci.isBlank()) {
                    "Total: ${semuaJurnal.size} jurnal"
                } else {
                    "Menampilkan ${hasilFilter.size} dari ${semuaJurnal.size} jurnal"
                }
        }

        if (hasilFilter.isEmpty()) {

            tvJurnalKosong.visibility = View.VISIBLE

            tvJurnalKosong.text =
                if (kataKunci.isBlank()) {
                    when (filterPeriode) {
                        FILTER_HARI_INI -> "Belum ada jurnal hari ini."
                        FILTER_MINGGU_INI -> "Belum ada jurnal minggu ini."
                        else -> "Belum ada jurnal. Silakan tambahkan jurnal."
                    }
                } else {
                    "Jurnal tidak ditemukan."
                }

        } else {
            tvJurnalKosong.visibility = View.GONE
        }
    }
}
