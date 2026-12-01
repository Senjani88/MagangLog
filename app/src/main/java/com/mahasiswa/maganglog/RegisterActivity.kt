
package com.mahasiswa.maganglog

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Inisialisasi Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Menghubungkan komponen tampilan
        val etNama = findViewById<EditText>(R.id.etNama)
        val etNim = findViewById<EditText>(R.id.etNim)
        val etProdi = findViewById<EditText>(R.id.etProdi)
        val etInstansi = findViewById<EditText>(R.id.etInstansi)
        val etEmail = findViewById<EditText>(R.id.etEmailRegister)
        val etPassword = findViewById<EditText>(R.id.etPasswordRegister)
        val etKonfirmasi =
            findViewById<EditText>(R.id.etKonfirmasiPassword)

        val btnDaftar = findViewById<TextView>(R.id.btnDaftar)
        val tvLogin = findViewById<TextView>(R.id.tvLogin)

        btnDaftar.setOnClickListener {

            val nama = etNama.text.toString().trim()
            val nim = etNim.text.toString().trim()
            val prodi = etProdi.text.toString().trim()
            val instansi = etInstansi.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val konfirmasi = etKonfirmasi.text.toString()

            // Validasi formulir
            when {
                nama.isEmpty() || nim.isEmpty() ||
                        prodi.isEmpty() || instansi.isEmpty() ||
                        email.isEmpty() || password.isEmpty() ||
                        konfirmasi.isEmpty() -> {

                    Toast.makeText(
                        this,
                        "Semua kolom harus diisi!",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                !android.util.Patterns.EMAIL_ADDRESS
                    .matcher(email).matches() -> {
                    etEmail.error = "Email tidak valid"
                }

                password.length < 6 -> {
                    etPassword.error = "Password minimal 6 karakter"
                }

                password != konfirmasi -> {
                    etKonfirmasi.error = "Password tidak sama"
                }

                else -> {

                    // Mencegah tombol ditekan berulang kali
                    btnDaftar.isEnabled = false
                    btnDaftar.text = "Memproses..."

                    // Membuat akun Firebase Authentication
                    auth.createUserWithEmailAndPassword(
                        email,
                        password
                    ).addOnCompleteListener { task ->

                        if (task.isSuccessful) {

                            val user = auth.currentUser

                            if (user != null) {

                                // Menyiapkan data profil mahasiswa
                                val dataMahasiswa = hashMapOf(
                                    "uid" to user.uid,
                                    "nama" to nama,
                                    "nim" to nim,
                                    "prodi" to prodi,
                                    "instansi" to instansi,
                                    "email" to email,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )

                                // Menyimpan profil ke Firestore
                                db.collection("users")
                                    .document(user.uid)
                                    .set(dataMahasiswa)
                                    .addOnSuccessListener {

                                        Toast.makeText(
                                            this,
                                            "Registrasi berhasil! Selamat datang di MagangLog.",
                                            Toast.LENGTH_LONG
                                        ).show()

                                        // Membuka Dashboard
                                        val intent = Intent(
                                            this,
                                            DashboardActivity::class.java
                                        )

                                        intent.putExtra("nama", nama)
                                        startActivity(intent)
                                        finish()
                                    }
                                    .addOnFailureListener { error ->

                                        btnDaftar.isEnabled = true
                                        btnDaftar.text = "Daftar Sekarang"

                                        Toast.makeText(
                                            this,
                                            "Akun berhasil dibuat, tetapi profil gagal disimpan: ${error.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }

                            } else {
                                btnDaftar.isEnabled = true
                                btnDaftar.text = "Daftar Sekarang"

                                Toast.makeText(
                                    this,
                                    "Akun dibuat, tetapi data pengguna tidak ditemukan.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }

                        } else {

                            btnDaftar.isEnabled = true
                            btnDaftar.text = "Daftar Sekarang"

                            Toast.makeText(
                                this,
                                "Registrasi gagal: ${task.exception?.localizedMessage}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        }

        // Kembali ke halaman Login
        tvLogin.setOnClickListener {
            finish()
        }
    }
}
