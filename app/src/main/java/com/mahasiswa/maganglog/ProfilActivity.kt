
package com.mahasiswa.maganglog

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.io.File

class ProfilActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvNama: TextView
    private lateinit var tvNim: TextView
    private lateinit var tvProdi: TextView
    private lateinit var tvUniversitas: TextView
    private lateinit var tvInstansi: TextView
    private lateinit var tvEmail: TextView
    private lateinit var imgFotoProfil: ImageView

    private var fileFotoKamera: File? = null
    private var pathFotoSaatIni: String? = null

    private val pilihGaleri =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                simpanFoto(uri)
            }
        }

    private val ambilFotoKamera =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { berhasil ->
            if (berhasil) {
                fileFotoKamera?.let {
                    tampilkanDanSimpanFoto(it)
                }
            } else {
                fileFotoKamera?.delete()
                fileFotoKamera = null
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profil)

        setupBottomNavigation(R.id.navProfil)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        tvNama = findViewById(R.id.tvProfilNama)
        tvNim = findViewById(R.id.tvProfilNim)
        tvProdi = findViewById(R.id.tvProfilProdi)
        tvUniversitas = findViewById(R.id.tvProfilUniversitas)
        tvInstansi = findViewById(R.id.tvProfilInstansi)
        tvEmail = findViewById(R.id.tvProfilEmail)
        imgFotoProfil = findViewById(R.id.imgFotoProfil)

        findViewById<TextView>(R.id.tvKembaliProfil)
            .setOnClickListener {
                finish()
            }

        findViewById<Button>(R.id.btnEditProfil)
            .setOnClickListener {
                bukaEditProfil()
            }

        findViewById<Button>(R.id.btnLogout)
            .setOnClickListener {
                konfirmasiLogout()
            }

        // Ikon kamera langsung di halaman Profil
        findViewById<ImageButton>(R.id.btnUbahFotoProfil)
            .setOnClickListener {
                tampilkanPilihanFoto()
            }
    }

    override fun onResume() {
        super.onResume()

        if (!::auth.isInitialized) return

        if (auth.currentUser == null) {
            kembaliKeLogin()
        } else {
            ambilProfil()
        }
    }

    private fun ambilProfil() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { dokumen ->

                if (dokumen.exists()) {
                    tvNama.text = dokumen.getString("nama") ?: "-"
                    tvNim.text = dokumen.getString("nim") ?: "-"
                    tvProdi.text = dokumen.getString("prodi") ?: "-"
                    tvUniversitas.text =
                        dokumen.getString("universitas")
                            ?: "Universitas Malikussaleh"
                    tvInstansi.text = dokumen.getString("instansi") ?: "-"
                    tvEmail.text = dokumen.getString("email")
                        ?: auth.currentUser?.email ?: "-"

                    // Foto milik akun yang sedang login
                    val pathFoto = dokumen.getString("fotoProfilPath")
                    pathFotoSaatIni = pathFoto

                    if (!pathFoto.isNullOrEmpty() && File(pathFoto).exists()) {
                        imgFotoProfil.setImageURI(null)
                        imgFotoProfil.setImageURI(Uri.fromFile(File(pathFoto)))
                    } else {
                        tampilkanFotoDefault()
                    }
                } else {
                    pathFotoSaatIni = null
                    tampilkanFotoDefault()
                }
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Gagal mengambil profil: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun tampilkanFotoDefault() {
        imgFotoProfil.setImageURI(null)
        imgFotoProfil.setImageResource(R.drawable.ic_default_profile)
    }

    private fun konfirmasiHapusFoto() {
        AlertDialog.Builder(this)
            .setTitle("Hapus Foto Profil")
            .setMessage("Apakah kamu yakin ingin menghapus foto profil?")
            .setPositiveButton("Hapus") { _, _ ->
                hapusFotoProfil()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun hapusFotoProfil() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .set(
                mapOf("fotoProfilPath" to FieldValue.delete()),
                SetOptions.merge()
            )
            .addOnSuccessListener {
                pathFotoSaatIni?.let { path ->
                    val fileLama = File(path)
                    if (fileLama.exists()) {
                        fileLama.delete()
                    }
                }
                buatFileFoto()?.let { fileDefault ->
                    if (fileDefault.exists()) {
                        fileDefault.delete()
                    }
                }
                fileFotoKamera = null
                pathFotoSaatIni = null

                tampilkanFotoDefault()

                Toast.makeText(
                    this,
                    "Foto profil berhasil dihapus",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Gagal menghapus foto profil: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun tampilkanPilihanFoto() {
        val pilihan = arrayOf(
            "Pilih dari Galeri",
            "Ambil dari Kamera",
            "Hapus Foto"
        )

        AlertDialog.Builder(this)
            .setTitle("Ubah Foto Profil")
            .setItems(pilihan) { _, posisi ->
                when (posisi) {
                    0 -> pilihGaleri.launch("image/*")
                    1 -> bukaKamera()
                    2 -> konfirmasiHapusFoto()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun buatFileFoto(): File? {
        val uid = auth.currentUser?.uid ?: return null

        val folder = File(filesDir, "foto_profil")

        if (!folder.exists()) {
            folder.mkdirs()
        }

        return File(folder, "$uid.jpg")
    }

    private fun bukaKamera() {
        try {
            val file = buatFileFoto() ?: return
            fileFotoKamera = file

            val uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                file
            )

            ambilFotoKamera.launch(uri)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Gagal membuka kamera: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun simpanFoto(uri: Uri) {
        try {
            val file = buatFileFoto() ?: return

            contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: throw Exception("Foto tidak dapat dibaca")

            tampilkanDanSimpanFoto(file)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Gagal menyimpan foto: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun tampilkanDanSimpanFoto(file: File) {
        val uid = auth.currentUser?.uid ?: return

        pathFotoSaatIni = file.absolutePath
        imgFotoProfil.setImageURI(null)
        imgFotoProfil.setImageURI(Uri.fromFile(file))

        db.collection("users")
            .document(uid)
            .update("fotoProfilPath", file.absolutePath)
            .addOnSuccessListener {
                Toast.makeText(
                    this,
                    "Foto profil berhasil diperbarui",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Gagal menyimpan data foto: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun bukaEditProfil() {
        if (auth.currentUser == null) {
            kembaliKeLogin()
            return
        }

        startActivity(
            Intent(this, EditProfilActivity::class.java)
        )
    }

    private fun konfirmasiLogout() {
        AlertDialog.Builder(this)
            .setTitle("Keluar dari Akun")
            .setMessage("Apakah kamu yakin ingin keluar dari MagangLog?")
            .setPositiveButton("Ya") { _, _ ->
                auth.signOut()

                Toast.makeText(
                    this,
                    "Berhasil keluar dari akun",
                    Toast.LENGTH_SHORT
                ).show()

                kembaliKeLogin()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun kembaliKeLogin() {
        val intent = Intent(this, MainActivity::class.java)

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
