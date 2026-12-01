package com.mahasiswa.maganglog

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

fun AppCompatActivity.setupBottomNavigation(currentNavId: Int) {
    val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottomNavigation) ?: return
    bottomNavigation.selectedItemId = currentNavId

    bottomNavigation.setOnItemSelectedListener { item ->
        if (item.itemId == currentNavId) {
            return@setOnItemSelectedListener true
        }

        val intent = when (item.itemId) {
            R.id.navHome -> Intent(this, DashboardActivity::class.java)
            R.id.navJurnal -> Intent(this, DaftarJurnalActivity::class.java)
            R.id.navTambah -> Intent(this, TambahJurnalActivity::class.java)
            R.id.navLaporan -> Intent(this, LaporanActivity::class.java)
            R.id.navProfil -> Intent(this, ProfilActivity::class.java)
            else -> null
        }

        if (intent != null) {
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
            true
        } else {
            false
        }
    }
}
