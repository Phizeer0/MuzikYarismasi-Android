package com.example.projemt1; // Paket adını gerekirse kendi projene göre düzenle

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;

public class MainActivity extends AppCompatActivity {

    // Arayüz elemanları
    TextView tvSarki, tvSure, tvSkor;
    Button btnA, btnB, btnC, btnD;

    // Veri listeleri
    ArrayList<String> sarkiListesi = new ArrayList<>();
    ArrayList<String> dogruCevaplar = new ArrayList<>();
    ArrayList<ArrayList<String>> tumSiklar = new ArrayList<>();

    int mevcutSoruIndex = 0;
    int anlikPuan = 0;
    CountDownTimer timer;
    SQLiteDatabase database;

    //  Gist'ten aldığın RAW linkini kesinlikle buraya yapıştır!
    String jsonUrl = "https://gist.githubusercontent.com/Phizeer0/605f9847eaf0b28cf8444e479780bb79/raw/cea3444e0f854746a7f664edff140ab1961b1c40/sarkilar.json";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Arayüzdeki nesneleri koda bağlama
        tvSarki = findViewById(R.id.tvSarki);
        tvSure = findViewById(R.id.tvSure);
        tvSkor = findViewById(R.id.tvSkor);
        btnA = findViewById(R.id.btnA);
        btnB = findViewById(R.id.btnB);
        btnC = findViewById(R.id.btnC);
        btnD = findViewById(R.id.btnD);

        // Veritabanını oluşturma (CoronaHafta15)
        try {
            database = this.openOrCreateDatabase("ProjeMT1_DB", MODE_PRIVATE, null);
            database.execSQL("CREATE TABLE IF NOT EXISTS skorlar (id INTEGER PRIMARY KEY, puan INTEGER)");
        } catch (Exception e) {
            e.printStackTrace();
        }

        // İnternetten verileri çekme işlemini başlatıyoruz
        new VeriIndirici().execute(jsonUrl);
    }

    // JSON Verilerini İndirme ve Ayrıştırma (Examples II & CoronaHafta10)
    private class VeriIndirici extends AsyncTask<String, Void, String> {
        @Override
        protected String doInBackground(String... urls) {
            String sonuc = "";
            try {
                URL url = new URL(urls[0]);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                InputStream in = connection.getInputStream();
                InputStreamReader reader = new InputStreamReader(in);
                int data = reader.read();
                while (data != -1) {
                    sonuc += (char) data;
                    data = reader.read();
                }
                return sonuc;
            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);
            if (s != null) {
                try {
                    JSONArray jsonArray = new JSONArray(s);
                    for (int i = 0; i < jsonArray.length(); i++) {
                        JSONObject obj = jsonArray.getJSONObject(i);
                        sarkiListesi.add(obj.getString("sarki"));
                        dogruCevaplar.add(obj.getString("dogru"));

                        ArrayList<String> siklar = new ArrayList<>();
                        siklar.add(obj.getString("dogru"));
                        siklar.add(obj.getString("b"));
                        siklar.add(obj.getString("c"));
                        siklar.add(obj.getString("d"));

                        // Şıkları karıştır
                        Collections.shuffle(siklar);
                        tumSiklar.add(siklar);
                    }
                    soruyuGoster();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    // Soruları Ekrana Basma ve Sayacı Başlatma (CoronaHafta7)
    public void soruyuGoster() {
        if (mevcutSoruIndex < sarkiListesi.size()) {
            tvSkor.setText("🏆 Skor: " + anlikPuan + " Puan");
            tvSarki.setText('"' + sarkiListesi.get(mevcutSoruIndex) + '"' + " şarkısı kime aittir?");

            ArrayList<String> siklar = tumSiklar.get(mevcutSoruIndex);
            btnA.setText(siklar.get(0));
            btnB.setText(siklar.get(1));
            btnC.setText(siklar.get(2));
            btnD.setText(siklar.get(3));

            if (timer != null) {
                timer.cancel();
            }
            timer = new CountDownTimer(20000, 1000) {
                @Override
                public void onTick(long millisUntilFinished) {
                    tvSure.setText("⏱️ Süre: " + millisUntilFinished / 1000);
                }

                @Override
                public void onFinish() {
                    mevcutSoruIndex++;
                    soruyuGoster(); // Süre bitince sonraki soruya atla
                }
            }.start();
        } else {
            oyunuBitirVeKaydet(); // Sorular bitince oyunu sonlandır
        }
    }

    // Şıklara Tıklanma Aksiyonu ve Tekrar Oyna Kontrolü (Android 2_3)
    public void cevapVer(View view) {
        Button basilanButon = (Button) view;
        String butonYazisi = basilanButon.getText().toString();

        // Oyun bitmişse ve "Tekrar Oyna" butonuna basılmışsa
        if (butonYazisi.equals("Tekrar Oyna 🔄")) {
            oyunuYenidenBaslat();
            return;
        }

        // Normal cevap veriliyorsa sayacı durdur
        if (timer != null) {
            timer.cancel();
        }

        String secilenCevap = butonYazisi;
        String dogruCevap = dogruCevaplar.get(mevcutSoruIndex);

        if (secilenCevap.equals(dogruCevap)) {
            anlikPuan += 10;
            Toast.makeText(this, "Doğru Cevap! +10 Puan", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Yanlış! Doğru Cevap: " + dogruCevap, Toast.LENGTH_SHORT).show();
        }

        mevcutSoruIndex++;
        soruyuGoster();
    }

    // Oyun Bitimi, Veritabanına Kayıt (CoronaHafta15)
    public void oyunuBitirVeKaydet() {
        if (timer != null) {
            timer.cancel();
        }
        try {
            database.execSQL("INSERT INTO skorlar (puan) VALUES (" + anlikPuan + ")");
            Toast.makeText(this, "Skor SQLite'a kaydedildi.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            e.printStackTrace();
        }

        tvSarki.setText("Oyun Bitti! Toplam Puanın: " + anlikPuan);
        tvSure.setText("⏱️ Süre: Bitti");

        // B, C, D butonlarını gizliyoruz
        btnB.setVisibility(View.INVISIBLE);
        btnC.setVisibility(View.INVISIBLE);
        btnD.setVisibility(View.INVISIBLE);

        // A butonunu Tekrar Oyna butonuna çeviriyoruz
        btnA.setText("Tekrar Oyna 🔄");

        // Oyun bitince otomatik olarak geçmiş skorlar tablosunu açıyoruz
        skorlariGoster(null);
    }

    // Oyunu Sıfırlama
    public void oyunuYenidenBaslat() {
        mevcutSoruIndex = 0;
        anlikPuan = 0;

        // Gizlenen butonları açıyoruz
        btnB.setVisibility(View.VISIBLE);
        btnC.setVisibility(View.VISIBLE);
        btnD.setVisibility(View.VISIBLE);

        // Soruları farklı bir sırayla sormak için şıkları karıştırıyoruz
        for (ArrayList<String> siklar : tumSiklar) {
            Collections.shuffle(siklar);
        }

        soruyuGoster();
    }

    // Geçmiş Skorları Cursor ile Çekip Dialog İçinde Gösterme (CoronaHafta14 & 15)
    public void skorlariGoster(View view) {
        try {
            Cursor cursor = database.rawQuery("SELECT * FROM skorlar ORDER BY id DESC", null);
            int puanIndex = cursor.getColumnIndex("puan");

            StringBuilder skorListesi = new StringBuilder();
            int sira = 1;

            if (cursor.moveToFirst()) {
                do {
                    int kayitliPuan = cursor.getInt(puanIndex);
                    skorListesi.append(sira).append(". Oyun: ").append(kayitliPuan).append(" Puan\n");
                    sira++;
                    if (sira > 10) break; // Sadece son 10 skoru göster
                } while (cursor.moveToNext());
            }
            cursor.close();

            if (skorListesi.length() == 0) {
                skorListesi.append("Henüz kayıtlı oyun skoru bulunamadı!");
            }

            // Alert Dialog oluşturma
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("🏆 Geçmiş Skor Tablosu (Son 10 Oyun)");
            builder.setMessage(skorListesi.toString());
            builder.setPositiveButton("Kapat", null);

            AlertDialog dialog = builder.create();
            dialog.show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Skorlar okunurken bir hata oluştu!", Toast.LENGTH_SHORT).show();
        }
    }
}