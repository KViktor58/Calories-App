package com.example.calories;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // --- SharedPreferences ---
        SharedPreferences profilePrefs = getSharedPreferences("ProfilePrefs", MODE_PRIVATE);
        SharedPreferences foodPrefs    = getSharedPreferences("FoodPrefs", MODE_PRIVATE);
        SharedPreferences kajaPrefs    = getSharedPreferences("KajaPrefs", MODE_PRIVATE);

        // --- Profil mezők ---
        EditText editAge    = findViewById(R.id.editTextNumber);
        EditText editHeight = findViewById(R.id.editTextNumber2);
        EditText editWeight = findViewById(R.id.editTextNumber3);

        // --- Dropdownok ---
        AutoCompleteTextView dropdownCel = findViewById(R.id.categoryDropdown);
        AutoCompleteTextView dropdownNem = findViewById(R.id.categoryDropdown2);

        String[] celOpciok = {"Tartás", "Fogyás", "Tömegelés"};
        String[] nemOpciok = {"Férfi", "Nő"};

        dropdownCel.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, celOpciok));
        dropdownNem.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, nemOpciok));

        // --- Mentett értékek visszatöltése ---
        if (profilePrefs.getInt("age", 0) != 0) {
            editAge.setText(String.valueOf(profilePrefs.getInt("age", 0)));
            editHeight.setText(String.valueOf(profilePrefs.getInt("height", 0)));

            float suly;
            try {
                suly = profilePrefs.getFloat("weight", 0f);
            } catch (ClassCastException e) {
                int regi = profilePrefs.getInt("weight", 0);
                profilePrefs.edit().remove("weight").apply();
                profilePrefs.edit().putFloat("weight", (float) regi).apply();
                suly = (float) regi;
            }

            editWeight.setText(suly == (int) suly
                    ? String.valueOf((int) suly)
                    : String.valueOf(suly));
        }
        dropdownCel.setText(profilePrefs.getString("cel", "Tartás"), false);
        dropdownNem.setText(profilePrefs.getString("nem", "Férfi"), false);

        // --- Étkezés checkboxok ---
        /*CheckBox breakfastCheckBox = findViewById(R.id.checkBoxBreakfast);
        CheckBox brunchCheckBox    = findViewById(R.id.checkBoxBrunch);
        CheckBox lunchCheckBox     = findViewById(R.id.checkBoxLunch);
        CheckBox snackCheckBox     = findViewById(R.id.checkBoxSnack);
        CheckBox dinnerCheckBox    = findViewById(R.id.checkBoxDinner);

        breakfastCheckBox.setChecked(foodPrefs.getBoolean("breakfast", false));
        brunchCheckBox.setChecked(foodPrefs.getBoolean("brunch", false));
        lunchCheckBox.setChecked(foodPrefs.getBoolean("lunch", false));
        snackCheckBox.setChecked(foodPrefs.getBoolean("snack", false));
        dinnerCheckBox.setChecked(foodPrefs.getBoolean("dinner", false));

        breakfastCheckBox.setOnCheckedChangeListener((b, isChecked) -> foodPrefs.edit().putBoolean("breakfast", isChecked).apply());
        brunchCheckBox.setOnCheckedChangeListener((b, isChecked)    -> foodPrefs.edit().putBoolean("brunch", isChecked).apply());
        lunchCheckBox.setOnCheckedChangeListener((b, isChecked)     -> foodPrefs.edit().putBoolean("lunch", isChecked).apply());
        snackCheckBox.setOnCheckedChangeListener((b, isChecked)     -> foodPrefs.edit().putBoolean("snack", isChecked).apply());
        dinnerCheckBox.setOnCheckedChangeListener((b, isChecked)    -> foodPrefs.edit().putBoolean("dinner", isChecked).apply());*/

        // --- Mentés gomb ---
        Button btnSave = findViewById(R.id.saveProfileButton);
        btnSave.setOnClickListener(v -> {

            String ageStr    = editAge.getText().toString();
            String heightStr = editHeight.getText().toString();
            String weightStr = editWeight.getText().toString();
            String cel       = dropdownCel.getText().toString();
            String nem       = dropdownNem.getText().toString();

            // Validáció
            if (ageStr.isEmpty() || heightStr.isEmpty() || weightStr.isEmpty()) {
                Toast.makeText(this, "Töltsd ki az összes mezőt!", Toast.LENGTH_SHORT).show();
                return;
            }

            int    kor      = Integer.parseInt(ageStr);
            double magassag = Double.parseDouble(heightStr);
            double suly     = Double.parseDouble(weightStr);
            boolean ferfi   = nem.equals("Férfi");

            // --- BMR (Mifflin-St Jeor) ---
            double bmr = ferfi
                    ? (10 * suly) + (6.25 * magassag) - (5 * kor) + 5
                    : (10 * suly) + (6.25 * magassag) - (5 * kor) - 161;

            // --- TDEE ---
            double tdee = bmr * 1.375;

            // --- Cél szerinti kalória ---
            int veglegesKcal;
            switch (cel) {
                case "Fogyás":    veglegesKcal = (int) (tdee - 500); break;
                case "Tömegelés": veglegesKcal = (int) (tdee + 300); break;
                default:          veglegesKcal = (int) tdee;         break;
            }

            // --- Makrók ---
            int feherje    = (int) ((veglegesKcal * 0.30) / 4);
            int zsir       = (int) ((veglegesKcal * 0.30) / 9);
            int szenhidrat = (int) ((veglegesKcal * 0.40) / 4);

            // --- Mentés ---
            profilePrefs.edit()
                    .putInt("age", kor)
                    .putInt("height", (int) magassag)
                    .putFloat("weight", (float) suly)
                    .putString("cel", cel)
                    .putString("nem", nem)
                    .apply();

            kajaPrefs.edit()
                    .putInt("napiCel", veglegesKcal)
                    .putInt("feherjeCel", feherje)
                    .putInt("zsirCel", zsir)
                    .putInt("szenhidratCel", szenhidrat)
                    .apply();

            Toast.makeText(this, "Profil elmentve! Napi cél: " + veglegesKcal + " kcal", Toast.LENGTH_LONG).show();
        });

        // --- Vissza gomb ---
        ImageButton btnBackMain = findViewById(R.id.backMainButton);
        btnBackMain.setOnClickListener(v -> finish());
    }
}