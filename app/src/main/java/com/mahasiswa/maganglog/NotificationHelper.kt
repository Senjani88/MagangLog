package com.mahasiswa.maganglog

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

data class RiwayatNotifikasi(
    val id: String,
    val judul: String,
    val pesan: String,
    val tanggal: String,
    val waktu: String,
    val timestamp: Long,
    val sudahDibaca: Boolean
)

object NotificationHelper {

    private const val CHANNEL_ID = "maganglog_channel"
    private const val PREFS_NAME = "maganglog_notifikasi_prefs"
    private const val KEY_PREFIX = "riwayat_notifikasi_"

    private fun getStorageKey(): String {
        val uid = try {
            FirebaseAuth.getInstance().currentUser?.uid
        } catch (_: Exception) {
            null
        } ?: "guest"
        return "$KEY_PREFIX$uid"
    }

    fun buatChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Notifikasi MagangLog",
                NotificationManager.IMPORTANCE_DEFAULT
            )

            val manager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }

    fun tampilkan(context: Context, judul: String, pesan: String) {
        simpanRiwayat(context, judul, pesan)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(judul)
            .setContentText(pesan)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(
            System.currentTimeMillis().toInt(),
            notification
        )
    }

    fun simpanRiwayat(context: Context, judul: String, pesan: String) {
        try {
            val sekarang = LocalDateTime.now()
            val localeId = Locale.forLanguageTag("id-ID")
            val tanggal = sekarang.format(DateTimeFormatter.ofPattern("dd MMM yyyy", localeId))
            val waktu = sekarang.format(DateTimeFormatter.ofPattern("HH:mm", localeId))

            val item = RiwayatNotifikasi(
                id = UUID.randomUUID().toString(),
                judul = judul,
                pesan = pesan,
                tanggal = tanggal,
                waktu = waktu,
                timestamp = System.currentTimeMillis(),
                sudahDibaca = false
            )

            val daftar = ambilRiwayat(context).toMutableList()
            daftar.add(0, item)
            simpanDaftar(context, daftar)
        } catch (_: Exception) {
            // Abaikan kegagalan penyimpanan lokal agar alur notifikasi utama tetap berjalan
        }
    }

    fun ambilRiwayat(context: Context): List<RiwayatNotifikasi> {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(getStorageKey(), null) ?: return emptyList()
            val jsonArray = JSONArray(raw)
            val hasil = mutableListOf<RiwayatNotifikasi>()

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                hasil.add(
                    RiwayatNotifikasi(
                        id = obj.optString("id", ""),
                        judul = obj.optString("judul", ""),
                        pesan = obj.optString("pesan", ""),
                        tanggal = obj.optString("tanggal", "-"),
                        waktu = obj.optString("waktu", "-"),
                        timestamp = obj.optLong("timestamp", 0L),
                        sudahDibaca = obj.optBoolean("sudahDibaca", false)
                    )
                )
            }

            hasil.sortedByDescending { it.timestamp }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun tandaiDibaca(context: Context, id: String) {
        val daftar = ambilRiwayat(context).map { item ->
            if (item.id == id) item.copy(sudahDibaca = true) else item
        }
        simpanDaftar(context, daftar)
    }

    fun tandaiSemuaDibaca(context: Context) {
        val daftar = ambilRiwayat(context).map { item ->
            if (item.sudahDibaca) item else item.copy(sudahDibaca = true)
        }
        simpanDaftar(context, daftar)
    }

    private fun simpanDaftar(context: Context, daftar: List<RiwayatNotifikasi>) {
        val jsonArray = JSONArray()
        for (item in daftar) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("judul", item.judul)
                put("pesan", item.pesan)
                put("tanggal", item.tanggal)
                put("waktu", item.waktu)
                put("timestamp", item.timestamp)
                put("sudahDibaca", item.sudahDibaca)
            }
            jsonArray.put(obj)
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(getStorageKey(), jsonArray.toString())
            .apply()
    }
}
