package com.bmkg.retrofit;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import com.bmkg.retrofit.api.ApiClient;
import com.bmkg.retrofit.api.ApiService;
import com.bmkg.retrofit.model.ResponseData;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class WeatherActivity extends AppCompatActivity {

    private static final String TAG = "WeatherActivity";
    // Deklarasi komponen UI (TextView, RecyclerView, dll.) Anda di sini

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weather); // Ganti dengan layout Anda

        // 1. Ambil Kode Wilayah (ADM4) dari Intent
        String adm4Code = getIntent().getStringExtra("kode_wilayah");

        if (adm4Code != null) {
            Log.d(TAG, "Menerima kode ADM4: " + adm4Code);
            Toast.makeText(this, "Mengambil cuaca untuk kode: " + adm4Code, Toast.LENGTH_SHORT).show();
            // 2. Panggil API Cuaca
            fetchWeatherData(adm4Code);
        } else {
            Toast.makeText(this, "Kesalahan: Kode wilayah tidak ditemukan.", Toast.LENGTH_LONG).show();
            finish(); // Tutup jika tidak ada kode
        }

        // Inisialisasi komponen UI Anda di sini
    }

    // --- Panggilan Retrofit untuk Mengambil Data Cuaca ---
    private void fetchWeatherData(String adm4Code) {
        ApiService apiService = ApiClient.getClient().create(ApiService.class);

        // Menggunakan method getForecastByAdm4 yang baru
        Call<ResponseData> call = apiService.getForecastByAdm4(adm4Code);

        call.enqueue(new Callback<ResponseData>() {
            @Override
            public void onResponse(Call<ResponseData> call, Response<ResponseData> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // Data cuaca berhasil didapatkan
                    ResponseData responseData = response.body();
                    // Lakukan Logika Tampilan:
                    // - Ambil data dari responseData
                    // - Update TextView, RecyclerView, dll. di WeatherActivity Anda
                    Log.d(TAG, "Data cuaca berhasil dimuat.");
                    // Contoh: displayData(responseData);
                } else {
                    Toast.makeText(WeatherActivity.this, "Gagal memuat data: " + response.message(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseData> call, Throwable t) {
                Log.e(TAG, "API Call Failed: " + t.getMessage());
                Toast.makeText(WeatherActivity.this, "Gagal koneksi server.", Toast.LENGTH_LONG).show();
            }
        });
    }
}