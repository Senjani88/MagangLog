
package com.mahasiswa.maganglog

import android.content.Intent
import android.os.Bundle
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setOnExitAnimationListener { splashScreenView ->
            val view = splashScreenView.view
            view.animate()
                .scaleX(1.25f)
                .scaleY(1.25f)
                .alpha(0f)
                .setDuration(600)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .withEndAction {
                    splashScreenView.remove()
                }
                .start()
        }

        auth = FirebaseAuth.getInstance()

        // Periksa sesi login yang masih aktif
        if (auth.currentUser != null) {
            bukaDashboard()
            return
        }

        setContentView(R.layout.activity_main)

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)

        val btnLogin = findViewById<TextView>(R.id.btnLogin)
        val tvRegister = findViewById<TextView>(R.id.tvRegister)
        val ivTogglePassword = findViewById<android.widget.ImageView>(R.id.ivTogglePassword)

        var isPasswordVisible = false
        ivTogglePassword?.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etPassword.transformationMethod = android.text.method.HideReturnsTransformationMethod.getInstance()
                ivTogglePassword.setImageResource(R.drawable.ic_eye_on)
            } else {
                etPassword.transformationMethod = android.text.method.PasswordTransformationMethod.getInstance()
                ivTogglePassword.setImageResource(R.drawable.ic_eye_off)
            }
            etPassword.setSelection(etPassword.text.length)
        }

        // Tombol Login
        btnLogin.setOnClickListener {

            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            when {
                email.isEmpty() -> {
                    etEmail.error = "Email harus diisi"
                }

                password.isEmpty() -> {
                    etPassword.error = "Password harus diisi"
                }

                else -> {
                    btnLogin.isEnabled = false
                    btnLogin.text = "Memeriksa..."

                    auth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->

                            btnLogin.isEnabled = true
                            btnLogin.text = "Login"

                            if (task.isSuccessful) {

                                Toast.makeText(
                                    this,
                                    "Login berhasil! Selamat datang.",
                                    Toast.LENGTH_SHORT
                                ).show()

                                bukaDashboard()

                            } else {

                                Toast.makeText(
                                    this,
                                    "Login gagal: ${task.exception?.localizedMessage}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                }
            }
        }

        // Menu Registrasi
        tvRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    // Membuka halaman Dashboard
    private fun bukaDashboard() {
        val intent = Intent(this, DashboardActivity::class.java)
        startActivity(intent)
        finish()
    }
}
