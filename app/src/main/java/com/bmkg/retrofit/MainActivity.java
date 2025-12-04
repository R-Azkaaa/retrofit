package com.bmkg.retrofit;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import com.bmkg.retrofit.model.ProvinceModel;
import com.bmkg.retrofit.model.CityModel;
import com.bmkg.retrofit.model.DistrictModel;
import com.bmkg.retrofit.model.VillageModel;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    // Deklarasi Spinners
    private Spinner spinnerProvince;
    private Spinner spinnerCity;
    private Spinner spinnerDistrict;
    private Spinner spinnerVillage;

    private List<ProvinceModel> provinceList;
    private CityModel semarangCity;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main); // Menggunakan layout baru

        spinnerProvince = findViewById(R.id.spinner_province);
        spinnerCity = findViewById(R.id.spinner_city);
        spinnerDistrict = findViewById(R.id.spinner_district);
        spinnerVillage = findViewById(R.id.spinner_village);

        // 1. Muat dan Parse Data Lokasi Hierarkis
        loadLocationData();

        // 2. Setup Spinners berjenjang
        if (provinceList != null && !provinceList.isEmpty()) {
            // Karena fokus di Jateng, kita langsung set dan kunci Provinsi dan Kota
            setupProvinceSpinner();
        } else {
            Toast.makeText(this, "Gagal memuat data lokasi (lokasi_hierarki.json). Pastikan file ada di folder assets.", Toast.LENGTH_LONG).show();
        }
    }

    // --- Helper Method untuk Memuat JSON Hierarkis (VERSI AMAN) ---
    private void loadLocationData() {
        String json;
        try {
            InputStream is = getAssets().open("lokasi_hierarki.json");
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();
            json = new String(buffer, StandardCharsets.UTF_8);

            Gson gson = new Gson();
            Type listType = new TypeToken<List<ProvinceModel>>(){}.getType();
            provinceList = gson.fromJson(json, listType);

            // Pengecekan Berlapis untuk menghindari IndexOutOfBoundsException atau NullPointerException
            if (provinceList == null || provinceList.isEmpty()) {
                // Jika parsing gagal total
                Log.e("MainActivity", "Error: provinceList is null or empty after parsing.");
                return;
            }

            ProvinceModel jg = provinceList.get(0);
            if (jg.getCities() == null || jg.getCities().isEmpty()) {
                // Jika Jawa Tengah tidak memiliki Kota
                Log.e("MainActivity", "Error: Cities list for the first province is null or empty.");
                return;
            }

            // Jika semua aman, baru ambil Kota Semarang (index 0)
            semarangCity = jg.getCities().get(0);

        } catch (IOException e) {
            Log.e("MainActivity", "Error reading location JSON file", e);
            e.printStackTrace();
            provinceList = new ArrayList<>();
        } catch (Exception e) {
            // Menangkap error umum lain (misalnya JsonSyntaxException yang terlewat)
            Log.e("MainActivity", "FATAL PARSING ERROR: " + e.getMessage());
            e.printStackTrace();
            provinceList = new ArrayList<>();
        }
    }

    // --- Setup Spinner Provinsi (Fixed: Jawa Tengah) ---
    private void setupProvinceSpinner() {
        // Hanya satu provinsi: Jawa Tengah
        List<String> provinceNames = new ArrayList<>();
        provinceNames.add(provinceList.get(0).getProvinceName());

        ArrayAdapter<String> provinceAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                provinceNames
        );
        provinceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerProvince.setAdapter(provinceAdapter);
        spinnerProvince.setEnabled(false); // Kunci agar user tahu sudah fixed di Jateng

        setupCitySpinner();
    }

    // --- Setup Spinner Kota (Fixed: Kota Semarang) ---
    private void setupCitySpinner() {
        if (semarangCity == null) return;

        // Hanya satu kota: Kota Semarang
        List<String> cityNames = new ArrayList<>();
        cityNames.add(semarangCity.getCityName());

        ArrayAdapter<String> cityAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                cityNames
        );
        cityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCity.setAdapter(cityAdapter);
        spinnerCity.setEnabled(false); // Kunci agar user tahu sudah fixed di Semarang

        // Lanjut ke pemilihan Kecamatan
        setupDistrictSpinner(semarangCity.getDistricts());
    }

    // --- Setup Spinner Kecamatan (Casading) ---
    private void setupDistrictSpinner(final List<DistrictModel> districts) {
        List<String> districtNames = new ArrayList<>();
        for (DistrictModel d : districts) {
            districtNames.add(d.getDistrictName());
        }

        ArrayAdapter<String> districtAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                districtNames
        );
        districtAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDistrict.setAdapter(districtAdapter);

        // Set default selection ke Mijen (sesuai permintaan)
        int defaultSelection = 0;
        for (int i = 0; i < districts.size(); i++) {
            if (districts.get(i).getDistrictName().equals("MIJEN")) {
                defaultSelection = i;
                break;
            }
        }
        spinnerDistrict.setSelection(defaultSelection);


        // Listener: Ketika Kecamatan dipilih, muat Kelurahan
        spinnerDistrict.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                DistrictModel selectedDistrict = districts.get(position);
                setupVillageSpinner(selectedDistrict.getVillages());
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });

        // Panggil setupVillageSpinner pertama kali dengan pilihan default (Mijen)
        setupVillageSpinner(districts.get(defaultSelection).getVillages());
    }

    // --- Setup Spinner Kelurahan (Casading) ---
    private void setupVillageSpinner(final List<VillageModel> villages) {
        List<String> villageNames = new ArrayList<>();
        for (VillageModel v : villages) {
            villageNames.add(v.getName());
        }

        ArrayAdapter<String> villageAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                villageNames
        );
        villageAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerVillage.setAdapter(villageAdapter);

        // Set default selection ke Wonolopo (sesuai permintaan)
        int defaultSelection = 0;
        for (int i = 0; i < villages.size(); i++) {
            if (villages.get(i).getName().contains("Wonolopo")) {
                defaultSelection = i;
                break;
            }
        }
        spinnerVillage.setSelection(defaultSelection);

        // Listener: Ketika Kelurahan dipilih, panggil WeatherActivity
        spinnerVillage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                VillageModel selectedVillage = villages.get(position);
                String adm4Code = selectedVillage.getAdm4Code(); // Kode ADM4 untuk API

                // Panggil WeatherActivity
                Intent intent = new Intent(MainActivity.this, WeatherActivity.class);
                intent.putExtra("kode_wilayah", adm4Code);
                startActivity(intent);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });
    }
}