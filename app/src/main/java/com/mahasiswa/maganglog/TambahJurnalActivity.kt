
package com.mahasiswa.maganglog

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class TambahJurnalActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var ivFoto: ImageView
    private lateinit var tvFotoKosong: TextView

    private var fotoTerpilih: File? = null
    private var fileKamera: File? = null

    private val izinNotifikasi = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diberikan ->
        if (diberikan) {
            Toast.makeText(
                this,
                "Izin notifikasi berhasil diberikan",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Memilih foto dari galeri
    private val pilihGaleri = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            simpanFotoLokal(uri)
        }
    }

    // Mengambil foto menggunakan kamera
    private val ambilFoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { berhasil ->
        if (berhasil) {
            fileKamera?.let {
                fotoTerpilih = it
                tampilkanFoto(it)
            }
        } else {
            fileKamera?.delete()
            fileKamera = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tambah_jurnal)

        setupBottomNavigation(R.id.navTambah)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        NotificationHelper.buatChannel(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                izinNotifikasi.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }

        val etTanggal = findViewById<EditText>(R.id.etTanggal)
        val etJamMulai = findViewById<EditText>(R.id.etJamMulai)
        val etJamSelesai = findViewById<EditText>(R.id.etJamSelesai)
        val etJudul = findViewById<EditText>(R.id.etJudul)
        val etDeskripsi = findViewById<EditText>(R.id.etDeskripsi)

        val btnSimpan = findViewById<TextView>(R.id.btnSimpanJurnal)
        val tvKembali = findViewById<TextView>(R.id.tvKembali)

        val btnKamera = findViewById<TextView>(R.id.btnAmbilFoto)
        val btnGaleri = findViewById<TextView>(R.id.btnPilihGaleri)
        val btnHapusFoto = findViewById<TextView>(R.id.btnHapusFoto)

        ivFoto = findViewById(R.id.ivFotoJurnal)
        tvFotoKosong = findViewById(R.id.tvFotoKosong)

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

        btnKamera.setOnClickListener {
            bukaKamera()
        }

        btnGaleri.setOnClickListener {
            pilihGaleri.launch("image/*")
        }

        btnHapusFoto.setOnClickListener {
            fotoTerpilih?.delete()
            fotoTerpilih = null
            ivFoto.setImageDrawable(null)
            ivFoto.visibility = ImageView.GONE
            tvFotoKosong.visibility = TextView.VISIBLE
            btnHapusFoto.visibility = TextView.GONE
        }

        btnSimpan.setOnClickListener {

            val tanggal = etTanggal.text.toString().trim()
            val jamMulai = etJamMulai.text.toString().trim()
            val jamSelesai = etJamSelesai.text.toString().trim()
            val judul = etJudul.text.toString().trim()
            val deskripsi = etDeskripsi.text.toString().trim()

            when {
                tanggal.isEmpty() ->
                    etTanggal.error = "Tanggal harus diisi"

                jamMulai.isEmpty() ->
                    etJamMulai.error = "Jam mulai harus diisi"

                jamSelesai.isEmpty() ->
                    etJamSelesai.error = "Jam selesai harus diisi"

                jamSelesai <= jamMulai ->
                    etJamSelesai.error =
                        "Jam selesai harus setelah jam mulai"

                judul.isEmpty() ->
                    etJudul.error = "Judul harus diisi"

                deskripsi.isEmpty() ->
                    etDeskripsi.error = "Deskripsi harus diisi"

                else -> simpanJurnal(
                    tanggal,
                    jamMulai,
                    jamSelesai,
                    judul,
                    deskripsi,
                    btnSimpan
                )
            }
        }
    }

    private fun buatFolderFoto(): File {
        val folder = File(filesDir, "foto_jurnal")
        if (!folder.exists()) {
            folder.mkdirs()
        }
        return folder
    }

    private fun bukaKamera() {
        try {
            val file = File(
                buatFolderFoto(),
                "kamera_${System.currentTimeMillis()}.jpg"
            )

            fileKamera = file

            val uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                file
            )

            ambilFoto.launch(uri)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Kamera gagal dibuka: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun simpanFotoLokal(uri: Uri) {
        try {
            val file = File(
                buatFolderFoto(),
                "galeri_${System.currentTimeMillis()}.jpg"
            )

            contentResolver.openInputStream(uri).use { input ->
                if (input == null) {
                    throw Exception("Foto tidak dapat dibaca")
                }

                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }

            fotoTerpilih = file
            tampilkanFoto(file)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Gagal mengambil foto: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun tampilkanFoto(file: File) {
        ivFoto.setImageURI(Uri.fromFile(file))
        ivFoto.visibility = ImageView.VISIBLE
        tvFotoKosong.visibility = TextView.GONE

        findViewById<TextView>(R.id.btnHapusFoto).visibility =
            TextView.VISIBLE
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
                        hour, minute
                    )
                )
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun simpanJurnal(
        tanggal: String,
        jamMulai: String,
        jamSelesai: String,
        judul: String,
        deskripsi: String,
        tombol: TextView
    ) {
        val user = auth.currentUser

        if (user == null) {
            Toast.makeText(
                this,
                "Silakan login kembali",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        val format = SimpleDateFormat(
            "dd-MM-yyyy",
            Locale.getDefault()
        )
        format.isLenient = false

        val tanggalValid = try {
            format.parse(tanggal) != null
        } catch (e: Exception) {
            false
        }

        if (!tanggalValid) {
            Toast.makeText(
                this,
                "Format tanggal tidak valid",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val dataJurnal = hashMapOf<String, Any>(
            "tanggal" to tanggal,
            "jamMulai" to jamMulai,
            "jamSelesai" to jamSelesai,
            "judul" to judul,
            "deskripsi" to deskripsi,
            "fotoPath" to (fotoTerpilih?.absolutePath ?: ""),
            "createdAt" to FieldValue.serverTimestamp()
        )

        tombol.isEnabled = false
        tombol.text = "Menyimpan..."

        db.collection("users")
            .document(user.uid)
            .collection("jurnal")
            .add(dataJurnal)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Jurnal berhasil disimpan!",
                    Toast.LENGTH_LONG
                ).show()

                NotificationHelper.tampilkan(
                    this,
                    "MagangLog",
                    "Jurnal aktivitas berhasil disimpan!"
                )

                finish()
            }
            .addOnFailureListener { error ->

                tombol.isEnabled = true
                tombol.text = "Simpan Jurnal"

                Toast.makeText(
                    this,
                    "Gagal menyimpan: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
