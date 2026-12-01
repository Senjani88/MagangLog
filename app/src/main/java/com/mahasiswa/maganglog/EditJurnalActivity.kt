
package com.mahasiswa.maganglog

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class EditJurnalActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var ivFotoJurnal: ImageView
    private lateinit var tvFotoKosong: TextView
    private lateinit var btnHapusFoto: TextView

    private var jurnalId = ""
    private var fotoPathAwal: String? = null
    private var fotoPathTerpilih: String? = null
    private var fileKamera: File? = null

    private val galeriLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                simpanFotoGaleri(uri)
            }
        }

    private val kameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { berhasil ->
            if (berhasil && fileKamera?.exists() == true) {
                fotoPathTerpilih = fileKamera?.absolutePath
                tampilkanFoto(fotoPathTerpilih)
            } else {
                fileKamera?.delete()
                fileKamera = null
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_jurnal)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etTanggal = findViewById<EditText>(R.id.etEditTanggal)
        val etJamMulai = findViewById<EditText>(R.id.etEditJamMulai)
        val etJamSelesai = findViewById<EditText>(R.id.etEditJamSelesai)
        val etJudul = findViewById<EditText>(R.id.etEditJudul)
        val etDeskripsi = findViewById<EditText>(R.id.etEditDeskripsi)

        val btnUpdate = findViewById<TextView>(R.id.btnUpdateJurnal)
        val tvKembali = findViewById<TextView>(R.id.tvKembaliEdit)

        ivFotoJurnal = findViewById(R.id.ivFotoJurnal)
        tvFotoKosong = findViewById(R.id.tvFotoKosong)
        btnHapusFoto = findViewById(R.id.btnHapusFoto)

        val btnAmbilFoto = findViewById<TextView>(R.id.btnAmbilFoto)
        val btnPilihGaleri = findViewById<TextView>(R.id.btnPilihGaleri)

        jurnalId = intent.getStringExtra("id") ?: ""

        etTanggal.setText(intent.getStringExtra("tanggal") ?: "")
        etJamMulai.setText(intent.getStringExtra("jamMulai") ?: "")
        etJamSelesai.setText(intent.getStringExtra("jamSelesai") ?: "")
        etJudul.setText(intent.getStringExtra("judul") ?: "")
        etDeskripsi.setText(intent.getStringExtra("deskripsi") ?: "")

        // Ambil foto lama langsung dari Firestore
        ambilFotoLama()

        tvKembali.setOnClickListener {
            finish()
        }

        etTanggal.setOnClickListener {
            val calendar = Calendar.getInstance()

            DatePickerDialog(
                this,
                { _, year, month, day ->
                    etTanggal.setText(
                        String.format(
                            Locale.getDefault(),
                            "%02d-%02d-%04d",
                            day, month + 1, year
                        )
                    )
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        etJamMulai.setOnClickListener {
            pilihJam(etJamMulai)
        }

        etJamSelesai.setOnClickListener {
            pilihJam(etJamSelesai)
        }

        btnAmbilFoto.setOnClickListener {
            bukaKamera()
        }

        btnPilihGaleri.setOnClickListener {
            galeriLauncher.launch("image/*")
        }

        btnHapusFoto.setOnClickListener {
            fotoPathTerpilih = null
            tampilkanFoto(null)
            Toast.makeText(this, "Foto dihapus dari jurnal", Toast.LENGTH_SHORT).show()
        }

        btnUpdate.setOnClickListener {
            val tanggal = etTanggal.text.toString().trim()
            val jamMulai = etJamMulai.text.toString().trim()
            val jamSelesai = etJamSelesai.text.toString().trim()
            val judul = etJudul.text.toString().trim()
            val deskripsi = etDeskripsi.text.toString().trim()

            when {
                tanggal.isEmpty() -> etTanggal.error = "Tanggal harus diisi"
                jamMulai.isEmpty() -> etJamMulai.error = "Jam mulai harus diisi"
                jamSelesai.isEmpty() -> etJamSelesai.error = "Jam selesai harus diisi"
                judul.isEmpty() -> etJudul.error = "Judul harus diisi"
                deskripsi.isEmpty() -> etDeskripsi.error = "Deskripsi harus diisi"

                else -> {
                    val format = SimpleDateFormat(
                        "dd-MM-yyyy",
                        Locale.getDefault()
                    )
                    format.isLenient = false

                    val tanggalValid = try {
                        format.parse(tanggal)
                        true
                    } catch (e: Exception) {
                        false
                    }

                    if (!tanggalValid) {
                        etTanggal.error = "Format tanggal harus dd-MM-yyyy"
                    } else {
                        updateJurnal(
                            tanggal,
                            jamMulai,
                            jamSelesai,
                            judul,
                            deskripsi,
                            btnUpdate
                        )
                    }
                }
            }
        }
    }

    private fun ambilFotoLama() {
        val user = auth.currentUser ?: return
        if (jurnalId.isEmpty()) return

        db.collection("users")
            .document(user.uid)
            .collection("jurnal")
            .document(jurnalId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    fotoPathAwal = document.getString("fotoPath")
                    fotoPathTerpilih = fotoPathAwal
                    tampilkanFoto(fotoPathTerpilih)
                }
            }
    }

    private fun tampilkanFoto(path: String?) {
        if (path != null && File(path).exists()) {
            ivFotoJurnal.setImageURI(Uri.fromFile(File(path)))
            ivFotoJurnal.visibility = ImageView.VISIBLE
            tvFotoKosong.visibility = TextView.GONE
            btnHapusFoto.visibility = TextView.VISIBLE
        } else {
            ivFotoJurnal.setImageDrawable(null)
            ivFotoJurnal.visibility = ImageView.GONE
            tvFotoKosong.visibility = TextView.VISIBLE
            btnHapusFoto.visibility = TextView.GONE
        }
    }

    private fun bukaKamera() {
        try {
            val folder = File(filesDir, "foto_jurnal")
            if (!folder.exists()) folder.mkdirs()

            val file = File(
                folder,
                "foto_edit_${System.currentTimeMillis()}.jpg"
            )

            fileKamera = file

            val uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                file
            )

            kameraLauncher.launch(uri)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Kamera gagal dibuka: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun simpanFotoGaleri(uri: Uri) {
        try {
            val folder = File(filesDir, "foto_jurnal")
            if (!folder.exists()) folder.mkdirs()

            val file = File(
                folder,
                "foto_edit_${System.currentTimeMillis()}.jpg"
            )

            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            } ?: throw Exception("Foto tidak dapat dibaca")

            fotoPathTerpilih = file.absolutePath
            tampilkanFoto(fotoPathTerpilih)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Gagal memilih foto: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun pilihJam(editText: EditText) {
        val calendar = Calendar.getInstance()

        TimePickerDialog(
            this,
            { _, hour, minute ->
                editText.setText(
                    String.format(
                        Locale.getDefault(),
                        "%02d:%02d",
                        hour,
                        minute
                    )
                )
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun updateJurnal(
        tanggal: String,
        jamMulai: String,
        jamSelesai: String,
        judul: String,
        deskripsi: String,
        tombol: TextView
    ) {
        val user = auth.currentUser

        if (user == null || jurnalId.isEmpty()) {
            Toast.makeText(
                this,
                "Data jurnal tidak ditemukan. Silakan login kembali.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val dataUpdate = hashMapOf<String, Any>(
            "tanggal" to tanggal,
            "jamMulai" to jamMulai,
            "jamSelesai" to jamSelesai,
            "judul" to judul,
            "deskripsi" to deskripsi,
            "fotoPath" to (fotoPathTerpilih ?: FieldValue.delete())
        )

        tombol.isEnabled = false
        tombol.text = "Menyimpan..."

        db.collection("users")
            .document(user.uid)
            .collection("jurnal")
            .document(jurnalId)
            .update(dataUpdate)
            .addOnSuccessListener {
                // Hapus foto lama jika sudah diganti atau dihapus
                if (fotoPathAwal != null &&
                    fotoPathAwal != fotoPathTerpilih
                ) {
                    File(fotoPathAwal!!).delete()
                }

                Toast.makeText(
                    this,
                    "Jurnal berhasil diperbarui!",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
            .addOnFailureListener { error ->
                tombol.isEnabled = true
                tombol.text = "Simpan Perubahan"

                Toast.makeText(
                    this,
                    "Gagal memperbarui jurnal: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
