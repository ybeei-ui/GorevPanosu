package com.example.gorevpanosu

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var rvGorevler: RecyclerView
    private lateinit var db: GorevDB
    private lateinit var tvKahramanAd: TextView

    // GÖREV 3 DEĞİŞKENLERİ
    private lateinit var sensorManager: SensorManager
    private var ivmeolcer: Sensor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvKahramanAd = findViewById(R.id.tvKahramanAd)
        rvGorevler = findViewById(R.id.rvGorevler)

        // Hata Avcısı Testi Düzeltildi: rvGeziler yerine rvGorevler yapıldı.
        rvGorevler.layoutManager = LinearLayoutManager(this)
        db = GorevDB(this)

        val btnYeniGorev: Button = findViewById(R.id.btnYeniGorev)
        btnYeniGorev.setOnClickListener {
            startActivity(Intent(this, EkleActivity::class.java))
        }

        // GÖREV 1: SharedPreferences ile Kahraman İsmi Okuma
        val sharedPref = getSharedPreferences("KahramanAyar", Context.MODE_PRIVATE)
        val kahramanIsmi = sharedPref.getString("isim", "Bilinmeyen Kahraman")
        tvKahramanAd.text = kahramanIsmi

        // GÖREV 3 SENSÖR KURULUMU
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        ivmeolcer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    override fun onResume() {
        super.onResume()

        // GÖREV 2: SQLite Okuma ve Zorluğa Göre Büyükten Küçüğe Sıralama
        listeyiYenile()

        // GÖREV 3 SENSÖR KAYDI
        ivmeolcer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        // Sensörü arka planda çalışıp şarj tüketmesin diye durduruyoruz
        sensorManager.unregisterListener(this)
    }

    // Görevleri veritabanından çekip sıralayan ve listeleyen yardımcı fonksiyon
    private fun listeyiYenile() {
        val hamListe = db.tumGorevleriGetir()
        // Zorluk derecesine göre en yüksekten en düşüğe sıralama
        val siraliListe = hamListe.sortedByDescending { it.zorluk }

        val adapter = GorevAdapter(siraliListe)
        rvGorevler.adapter = adapter
    }

    // GÖREV 3 SENSÖR METOTLARI (Panik Modu)
    override fun onSensorChanged(event: SensorEvent?) {
        if (event != null && event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            // Toplam ivme hesabı (Yerçekimi ivmesi dahil)
            val ivme = sqrt(x * x + y * y + z * z)

            // Şiddetli sallama kontrolü (Yerçekimi ~9.8 m/s² olduğu için ani hareket ivmesi > 15 hassas bir değerdir)
            if (ivme > 15) {
                db.tumunuSil() // Veritabanını temizle
                listeyiYenile() // Ekranı güncelle
                Toast.makeText(this, "Tüm Görevler İptal Edildi!", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Bu sınav kapsamında boş bırakılabilir.
    }
}