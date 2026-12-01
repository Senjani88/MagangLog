
package com.mahasiswa.maganglog

import android.os.Bundle
import android.content.Intent
import android.widget.TextView
import android.widget.Toast
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import android.net.Uri

class DetailJurnalActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private var jurnalId = ""
    private var jamMulai = ""
    private var jamSelesai = ""

    private lateinit var tvTanggal: TextView
    private lateinit var tvJudul: TextView
    private lateinit var tvJam: TextView
    private lateinit var tvDeskripsi: TextView
    private lateinit var ivDetailFoto: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_jurnal)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        tvTanggal = findViewById(R.id.tvDetailTanggal)
        tvJudul = findViewById(R.id.tvDetailJudul)
        tvJam = findViewById(R.id.tvDetailJam)
        tvDeskripsi = findViewById(R.id.tvDetailDeskripsi)
        ivDetailFoto = findViewById(R.id.ivDetailFoto)

        val tvKembali = findViewById<TextView>(R.id.tvKembaliDetail)
        val btnEdit = findViewById<TextView>(R.id.btnEditJurnal)
        val btnHapus = findViewById<TextView>(R.id.btnHapusJurnal)

        jurnalId = intent.getStringExtra("id") ?: ""
        jamMulai = intent.getStringExtra("jamMulai") ?: ""
        jamSelesai = intent.getStringExtra("jamSelesai") ?: ""

        tvTanggal.text = intent.getStringExtra("tanggal") ?: "-"
        tvJudul.text = intent.getStringExtra("judul") ?: "-"
        tvJam.text = "$jamMulai - $jamSelesai"
        tvDeskripsi.text = intent.getStringExtra("deskripsi") ?: "-"

        tvKembali.setOnClickListener {
            finish()
        }

        btnEdit.setOnClickListener {
            val editIntent = Intent(this, EditJurnalActivity::class.java)

            editIntent.putExtra("id", jurnalId)
            editIntent.putExtra("tanggal", tvTanggal.text.toString())
            editIntent.putExtra("jamMulai", jamMulai)
            editIntent.putExtra("jamSelesai", jamSelesai)
            editIntent.putExtra("judul", tvJudul.text.toString())
            editIntent.putExtra("deskripsi", tvDeskripsi.text.toString())

            startActivity(editIntent)
        }

        btnHapus.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Hapus Jurnal")
                .setMessage("Apakah kamu yakin ingin menghapus jurnal ini?")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus") { _, _ ->
                    hapusJurnal()
                }
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        ambilDataTerbaru()
    }

    private fun hapusJurnal() {

        val uid = auth.currentUser?.uid

        if (uid == null || jurnalId.isEmpty()) {
            Toast.makeText(
                this,
                "Data jurnal tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val docRef = db.collection("users")
            .document(uid)
            .collection("jurnal")
            .document(jurnalId)

        docRef.get()
            .addOnSuccessListener { snapshot ->

                val data = snapshot.data

                if (data == null) {
                    Toast.makeText(
                        this,
                        "Data jurnal tidak ditemukan",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@addOnSuccessListener
                }

                docRef.delete()
                    .addOnSuccessListener {

                        val resultIntent = Intent()

                        resultIntent.putExtra("deletedId", jurnalId)
                        resultIntent.putExtra(
                            "tanggal",
                            data["tanggal"] as? String ?: ""
                        )
                        resultIntent.putExtra(
                            "jamMulai",
                            data["jamMulai"] as? String ?: ""
                        )
                        resultIntent.putExtra(
                            "jamSelesai",
                            data["jamSelesai"] as? String ?: ""
                        )
                        resultIntent.putExtra(
                            "judul",
                            data["judul"] as? String ?: ""
                        )
                        resultIntent.putExtra(
                            "deskripsi",
                            data["deskripsi"] as? String ?: ""
                        )
                        resultIntent.putExtra(
                            "fotoPath",
                            data["fotoPath"] as? String ?: ""
                        )

                        setResult(RESULT_OK, resultIntent)
                        finish()
                    }
                    .addOnFailureListener {
                        Toast.makeText(
                            this,
                            "Gagal menghapus jurnal",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Gagal mengambil data jurnal",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun ambilDataTerbaru() {

        val uid = auth.currentUser?.uid ?: return

        if (jurnalId.isEmpty()) return

        db.collection("users")
            .document(uid)
            .collection("jurnal")
            .document(jurnalId)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {

                    val tanggal = document.getString("tanggal") ?: "-"
                    jamMulai = document.getString("jamMulai") ?: "-"
                    jamSelesai = document.getString("jamSelesai") ?: "-"
                    val judul = document.getString("judul") ?: "-"
                    val deskripsi = document.getString("deskripsi") ?: ""

                    tvTanggal.text = tanggal
                    tvJudul.text = judul
                    tvJam.text = "$jamMulai - $jamSelesai"
                    tvDeskripsi.text = deskripsi

                    val fotoPath = document.getString("fotoPath") ?: ""

                    if (fotoPath.isNotEmpty()) {
                        val fileFoto = File(fotoPath)

                        if (fileFoto.exists()) {
                            ivDetailFoto.setImageURI(Uri.fromFile(fileFoto))
                            ivDetailFoto.visibility = ImageView.VISIBLE
                        } else {
                            ivDetailFoto.visibility = ImageView.GONE
                        }
                    } else {
                        ivDetailFoto.visibility = ImageView.GONE
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Gagal mengambil data terbaru",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }
}
