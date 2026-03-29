package com.example.calories;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class AddCaloriesActivity extends AppCompatActivity {

    private TextView tvTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_calories);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });






        ImageButton btnBackMain = findViewById(R.id.backMainButton2);
        btnBackMain.setOnClickListener(v -> finish());

        Button btnAddData = findViewById(R.id.addDataButton);
        CheckBox addFoodToLibraryCheckBox = findViewById(R.id.addFoodToLibraryCheckBox);

        EditText editNev  = findViewById(R.id.editTextFoodName);
        EditText editKcal = findViewById(R.id.editTextNumber4);
        EditText editProt = findViewById(R.id.editTextNumber5);
        EditText editCarb = findViewById(R.id.editTextNumber6);
        EditText editFat  = findViewById(R.id.editTextNumber7);




        CheckBox addFoodToStatisticsCheckBox = findViewById(R.id.addFoodToStatisticsCheckBox);
        boolean isFromLibrary = getIntent().getBooleanExtra("from_library", false);
        boolean maskepp = getIntent().getBooleanExtra("maskepp", false);
        boolean szerkesztes = getIntent().getBooleanExtra("szerkesztes", false);

        if (isFromLibrary && !maskepp) {
            addFoodToStatisticsCheckBox.setChecked(false);
            addFoodToLibraryCheckBox.setChecked(true);
        }

        if (maskepp) {
            addFoodToLibraryCheckBox.setVisibility(View.GONE);
            addFoodToStatisticsCheckBox.setVisibility(View.GONE);
            addFoodToStatisticsCheckBox.setChecked(true);

            tvTitle = findViewById(R.id.textView7);
            tvTitle.setText("Kaja hozzáadása másképp");

            editNev.setText(getIntent().getStringExtra("nev"));
            editKcal.setText(String.valueOf(getIntent().getIntExtra("kcal", 0)));
            editProt.setText(String.valueOf(getIntent().getFloatExtra("feherje", 0)));
            editCarb.setText(String.valueOf(getIntent().getFloatExtra("szenhidrat", 0)));
            editFat.setText(String.valueOf(getIntent().getFloatExtra("zsir", 0)));
        }

        if (szerkesztes) {
            addFoodToLibraryCheckBox.setVisibility(View.GONE);
            addFoodToStatisticsCheckBox.setVisibility(View.GONE);

            tvTitle = findViewById(R.id.textView7);
            tvTitle.setText("Kaja szerkesztése");

            editNev.setText(getIntent().getStringExtra("nev"));
            editKcal.setText(String.valueOf(getIntent().getIntExtra("kcal", 0)));
            editProt.setText(String.valueOf(getIntent().getFloatExtra("feherje", 0)));
            editCarb.setText(String.valueOf(getIntent().getFloatExtra("szenhidrat", 0)));
            editFat.setText(String.valueOf(getIntent().getFloatExtra("zsir", 0)));
        }



        btnAddData.setOnClickListener(v -> {
            String nevValue  = editNev.getText().toString();
            String kcalValue = editKcal.getText().toString();
            String protValue = editProt.getText().toString();
            String carbValue = editCarb.getText().toString();
            String fatValue  = editFat.getText().toString();

            if (kcalValue.isEmpty() || protValue.isEmpty() || carbValue.isEmpty() || fatValue.isEmpty()) {
                Toast.makeText(this, "Töltsd ki az összes mezőt!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (szerkesztes) {
                // Felülírjuk a meglévő kártyát a FoodLibPrefs-ben
                SharedPreferences foodLibPrefs = getSharedPreferences("FoodLibPrefs", MODE_PRIVATE);
                String json = foodLibPrefs.getString("kajaLista", "[]");
                try {
                    JSONArray jsonArray = new JSONArray(json);
                    int index = getIntent().getIntExtra("szerkesztesIndex", -1);
                    if (index >= 0 && index < jsonArray.length()) {
                        JSONObject obj = jsonArray.getJSONObject(index);
                        obj.put("nev", nevValue);
                        obj.put("kcal", Integer.parseInt(kcalValue));
                        obj.put("feherje", String.valueOf(Float.parseFloat(protValue)));
                        obj.put("szenhidrat", String.valueOf(Float.parseFloat(carbValue)));
                        obj.put("zsir", String.valueOf(Float.parseFloat(fatValue)));
                        jsonArray.put(index, obj);
                    }
                    foodLibPrefs.edit().putString("kajaLista", jsonArray.toString()).apply();
                    Toast.makeText(this, nevValue + " szerkesztve!", Toast.LENGTH_SHORT).show();
                } catch (JSONException e) {
                    e.printStackTrace();
                }
                finish();
                return;
            }

            // Kalória hozzáadása a napi összeghez
            if (addFoodToStatisticsCheckBox.isChecked() && !nevValue.isEmpty()) {
                SharedPreferences kajaPrefs = getSharedPreferences("KajaPrefs", MODE_PRIVATE);
                kajaPrefs.edit()
                        .putInt("jelenlegiKcal", kajaPrefs.getInt("jelenlegiKcal", 0) + Integer.parseInt(kcalValue))
                        .putFloat("jelenlegiProt", kajaPrefs.getFloat("jelenlegiProt", 0) + Float.parseFloat(protValue))
                        .putFloat("jelenlegiCarb", kajaPrefs.getFloat("jelenlegiCarb", 0) + Float.parseFloat(carbValue))
                        .putFloat("jelenlegiFat", kajaPrefs.getFloat("jelenlegiFat", 0) + Float.parseFloat(fatValue))
                        .apply();

                MainActivity.napiKajaHozzaad(this, nevValue,
                        Integer.parseInt(kcalValue),
                        Float.parseFloat(protValue),
                        Float.parseFloat(carbValue),
                        Float.parseFloat(fatValue));
            }

            // Ha be van pipálva, mentés a könyvtárba
            if (addFoodToLibraryCheckBox.isChecked() && !nevValue.isEmpty()) {
                SharedPreferences foodLibPrefs = getSharedPreferences("FoodLibPrefs", MODE_PRIVATE);

                // Betöltjük a meglévő listát
                List<FoodLibraryActivity.Kaja> lista = new ArrayList<>();
                String json = foodLibPrefs.getString("kajaLista", "[]");
                try {
                    JSONArray jsonArray = new JSONArray(json);
                    for (int i = 0; i < jsonArray.length(); i++) {
                        JSONObject obj = jsonArray.getJSONObject(i);
                        lista.add(new FoodLibraryActivity.Kaja(
                                obj.getString("nev"),
                                obj.getInt("kcal"),
                                Float.parseFloat(obj.getString("feherje")),
                                Float.parseFloat(obj.getString("szenhidrat")),
                                Float.parseFloat(obj.getString("zsir")),
                                obj.getString("tag")
                        ));
                    }
                    // Hozzáadjuk az újat
                    lista.add(new FoodLibraryActivity.Kaja(
                            nevValue,
                            Integer.parseInt(kcalValue),
                            Float.parseFloat(protValue),
                            Float.parseFloat(carbValue),
                            Float.parseFloat(fatValue),
                            "reggeli"
                    ));

                    // Visszamentjük
                    JSONArray ujArray = new JSONArray();
                    for (FoodLibraryActivity.Kaja k : lista) {
                        JSONObject obj = new JSONObject();
                        obj.put("nev", k.nev);
                        obj.put("kcal", k.kcal);
                        obj.put("feherje",    String.valueOf(k.feherje));
                        obj.put("szenhidrat", String.valueOf(k.szenhidrat));
                        obj.put("zsir",       String.valueOf(k.zsir));
                        obj.put("tag", k.tag);
                        ujArray.put(obj);
                    }
                    foodLibPrefs.edit().putString("kajaLista", ujArray.toString()).apply();

                    Toast.makeText(this, nevValue + " elmentve a könyvtárba!", Toast.LENGTH_SHORT).show();

                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }

            finish();
        });





    }
}