
package com.mahasiswa.maganglog

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EditProfilActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var etNama: EditText
    private lateinit var etNim: EditText
    private lateinit var etProdi: EditText
    private lateinit var etUniversitas: EditText
    private lateinit var etInstansi: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profil)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Menghubungkan komponen input
        etNama = findViewById(R.id.etEditNamaProfil)
        etNim = findViewById(R.id.etEditNimProfil)
        etProdi = findViewById(R.id.etEditProdiProfil)
        etUniversitas = findViewById(R.id.etEditUniversitasProfil)
        etInstansi = findViewById(R.id.etEditInstansiProfil)

        // Mengambil data profil sebelumnya
        ambilDataProfil()

        // Tombol simpan
        findViewById<Button>(R.id.btnSimpanEditProfil)
            .setOnClickListener {
                simpanPerubahan()
            }

        // Tombol batal
        findViewById<Button>(R.id.btnBatalEditProfil)
            .setOnClickListener {
                finish()
            }
    }

    // Mengambil data profil dari Firestore
    private fun ambilDataProfil() {

        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { dokumen ->

                if (dokumen.exists()) {

                    etNama.setText(
                        dokumen.getString("nama") ?: ""
                    )

                    etNim.setText(
                        dokumen.getString("nim") ?: ""
                    )

                    etProdi.setText(
                        dokumen.getString("prodi") ?: ""
                    )

                    etUniversitas.setText(
                        dokumen.getString("universitas")
                            ?: "Universitas Malikussaleh"
                    )

                    etInstansi.setText(
                        dokumen.getString("instansi") ?: ""
                    )
                }
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Gagal mengambil data profil: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    // Menyimpan perubahan profil
    private fun simpanPerubahan() {

        val uid = auth.currentUser?.uid ?: return

        val nama = etNama.text.toString().trim()
        val nim = etNim.text.toString().trim()
        val prodi = etProdi.text.toString().trim()
        val universitas = etUniversitas.text.toString().trim()
        val instansi = etInstansi.text.toString().trim()

        // Validasi data
        if (
            nama.isEmpty() ||
            nim.isEmpty() ||
            prodi.isEmpty() ||
            universitas.isEmpty() ||
            instansi.isEmpty()
        ) {
            Toast.makeText(
                this,
                "Semua data harus diisi",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Data yang akan diperbarui
        val dataUpdate = hashMapOf<String, Any>(
            "nama" to nama,
            "nim" to nim,
            "prodi" to prodi,
            "universitas" to universitas,
            "instansi" to instansi
        )

        db.collection("users")
            .document(uid)
            .update(dataUpdate)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Profil berhasil diperbarui",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
            .addOnFailureListener { error ->

                Toast.makeText(
                    this,
                    "Gagal memperbarui profil: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
