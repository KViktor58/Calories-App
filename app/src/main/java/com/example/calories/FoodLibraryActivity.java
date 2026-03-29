package com.example.calories;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FoodLibraryActivity extends AppCompatActivity {

    List<Kaja> mindenKaja = new ArrayList<>();
    SharedPreferences foodLibPrefs;







    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_food_library);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });






        foodLibPrefs = getSharedPreferences("FoodLibPrefs", MODE_PRIVATE);



        ImageButton btnOpenAddCalories = findViewById(R.id.addFoodButton);
        btnOpenAddCalories.setOnClickListener(v -> {
            // 1. Létrehozzuk az Intent-et
            Intent intent = new Intent(this, AddCaloriesActivity.class);

            // 2. Beletesszük a "titkos üzenetet"
            intent.putExtra("from_library", true);

            // 3. Elindítjuk az Activity-t az üzenettel együtt
            startActivity(intent);
        });


        // Alapértelmezettek betöltése / frissítése
        alapertelmezettekFrissitese();
        mindenKaja = betoltesJSON();

        // Vissza gomb
        ImageButton btnBackMain = findViewById(R.id.backMainButton3);
        btnBackMain.setOnClickListener(v -> finish());

        // Dropdown
        String[] kategoriak = getResources().getStringArray(R.array.kategoriak_tomb);
        AutoCompleteTextView dropdown = findViewById(R.id.categoryDropdown);
        dropdown.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, kategoriak));
        dropdown.setOnItemClickListener((parent, view, position, id) -> {
            szures(parent.getItemAtPosition(position).toString());
        });

        // Alapból mindent mutat
        szures("Összes");
    }

    @Override
    protected void onResume() {
        super.onResume();
        mindenKaja = betoltesJSON();
        szures(aktivisKategoria);
    }

    private void alapertelmezettekFrissitese() {
        try {
            InputStream is = getAssets().open("default_foods.json");
            byte[] buffer = new byte[is.available()];
            is.read(buffer);
            is.close();
            String json = new String(buffer, "UTF-8");

            JSONObject root = new JSONObject(json);
            int ujVerzio = root.getInt("verzio");
            int mentettVerzio = foodLibPrefs.getInt("defaultVerzio", 0);

            if (ujVerzio > mentettVerzio) {
                JSONArray ujAlapok = root.getJSONArray("kajak");

                // User kajáinak nevei, hogy ne duplikáljunk
                List<Kaja> userKajak = betoltesJSON();
                Set<String> userNevek = new HashSet<>();
                for (Kaja k : userKajak) {
                    userNevek.add(k.nev.toLowerCase());
                }

                // Új alapértelmezettek hozzáadása ha még nincs ilyen nevű
                for (int i = 0; i < ujAlapok.length(); i++) {
                    JSONObject obj = ujAlapok.getJSONObject(i);
                    String nev = obj.getString("nev");
                    if (!userNevek.contains(nev.toLowerCase())) {
                        userKajak.add(new Kaja(
                                nev,
                                obj.getInt("kcal"),
                                obj.getInt("feherje"),
                                obj.getInt("szenhidrat"),
                                obj.getInt("zsir"),
                                obj.getString("tag")
                        ));
                    }
                }

                mentesJSON(userKajak);
                foodLibPrefs.edit().putInt("defaultVerzio", ujVerzio).apply();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }



    private String aktivisKategoria = "Összes";
    private void szures(String kivalasztottTag) {



        aktivisKategoria = kivalasztottTag;
        LinearLayout container = findViewById(R.id.mainContainer);
        container.removeAllViews();

        for (Kaja k : mindenKaja) {
            if (kivalasztottTag.equals("Összes") || k.tag.equalsIgnoreCase(kivalasztottTag)) {
                View kajaSor = getLayoutInflater().inflate(R.layout.item_food_card, container, false);
                TextView nev = kajaSor.findViewById(R.id.cardHeader);
                nev.setText(k.nev + " - " + k.kcal + " kcal");
                TextView info = kajaSor.findViewById(R.id.cardDetails);
                info.setText("F: " + formatMakro(k.feherje) + "g | SZ: " + formatMakro(k.szenhidrat) + "g | ZS: " + formatMakro(k.zsir) + "g");



                // Counter lekérése a SharedPreferences-ből
                SharedPreferences counterPrefs = getSharedPreferences("CounterPrefs", MODE_PRIVATE);
                ImageView counterIcon = kajaSor.findViewById(R.id.counterIcon);
                TextView counterTextView = kajaSor.findViewById(R.id.counterTextView);

                int currentCounter = counterPrefs.getInt("counter_" + k.nev, 0);

                // Alapból rejtett, csak ha counter > 0 mutatjuk
                if (currentCounter > 0) {
                    counterIcon.setVisibility(View.VISIBLE);
                    counterTextView.setVisibility(View.VISIBLE);
                    counterTextView.setText(String.valueOf(currentCounter));
                } else {
                    counterIcon.setVisibility(View.GONE);
                    counterTextView.setVisibility(View.GONE);
                }




                // Három pontos menü
                ImageButton btnMenu = kajaSor.findViewById(R.id.imageOptionsButton);
                btnMenu.setOnClickListener(v -> {
                    PopupMenu popup = new PopupMenu(this, btnMenu);
                    popup.getMenuInflater().inflate(R.menu.menu_food_card, popup.getMenu());


                    try {
                        java.lang.reflect.Field field = popup.getClass().getDeclaredField("mPopup");
                        field.setAccessible(true);
                        Object menuPopupHelper = field.get(popup);
                        Class<?> cls = Class.forName("com.android.internal.view.menu.MenuPopupHelper");
                        java.lang.reflect.Method method = cls.getDeclaredMethod("setForceShowIcon", boolean.class);
                        method.setAccessible(true);
                        method.invoke(menuPopupHelper, true);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }


                    popup.setOnMenuItemClickListener(item -> {
                        int id = item.getItemId();




                        if (id == R.id.menu_hozzaadas) {
                            SharedPreferences kajaPrefs = getSharedPreferences("KajaPrefs", MODE_PRIVATE);
                            kajaPrefs.edit()
                                    .putInt("jelenlegiKcal",   kajaPrefs.getInt("jelenlegiKcal", 0) + k.kcal)
                                    .putFloat("jelenlegiProt", kajaPrefs.getFloat("jelenlegiProt", 0) + k.feherje)
                                    .putFloat("jelenlegiCarb", kajaPrefs.getFloat("jelenlegiCarb", 0) + k.szenhidrat)
                                    .putFloat("jelenlegiFat",  kajaPrefs.getFloat("jelenlegiFat", 0) + k.zsir)
                                    .apply();


                            // Counter növelése
                            //SharedPreferences counterPrefs = getSharedPreferences("CounterPrefs", MODE_PRIVATE);
                            int ujCounter = counterPrefs.getInt("counter_" + k.nev, 0) + 1;
                            counterPrefs.edit().putInt("counter_" + k.nev, ujCounter).apply();

                            // UI frissítése
                            counterIcon.setVisibility(View.VISIBLE);
                            counterTextView.setVisibility(View.VISIBLE);
                            counterTextView.setText(String.valueOf(ujCounter));

                            MainActivity.napiKajaHozzaad(this, k.nev, k.kcal, k.feherje, k.szenhidrat, k.zsir);

                            Toast.makeText(this, k.nev + " hozzáadva!", Toast.LENGTH_SHORT).show();
                            return true;

                        } else if (id == R.id.menu_eltavolitas) {
                            // Csak akkor csinálunk valamit ha counter > 0
                            int jelenlegiCounter = counterPrefs.getInt("counter_" + k.nev, 0);
                            if (jelenlegiCounter <= 0) {
                                Toast.makeText(this, "Nincs mit eltávolítani!", Toast.LENGTH_SHORT).show();
                                return true;
                            }

                            SharedPreferences kajaPrefs = getSharedPreferences("KajaPrefs", MODE_PRIVATE);
                            kajaPrefs.edit()
                                    .putInt("jelenlegiKcal",   Math.max(0, kajaPrefs.getInt("jelenlegiKcal", 0) - k.kcal))
                                    .putFloat("jelenlegiProt", Math.max(0, kajaPrefs.getFloat("jelenlegiProt", 0) - k.feherje))
                                    .putFloat("jelenlegiCarb", Math.max(0, kajaPrefs.getFloat("jelenlegiCarb", 0) - k.szenhidrat))
                                    .putFloat("jelenlegiFat",  Math.max(0, kajaPrefs.getFloat("jelenlegiFat", 0) - k.zsir))
                                    .apply();

                            int ujCounter = jelenlegiCounter - 1;
                            counterPrefs.edit().putInt("counter_" + k.nev, ujCounter).apply();

                            if (ujCounter > 0) {
                                counterTextView.setText(String.valueOf(ujCounter));
                            } else {
                                counterIcon.setVisibility(View.GONE);
                                counterTextView.setVisibility(View.GONE);
                            }

                            MainActivity.napiKajaEltavolit(this, k.nev);

                            Toast.makeText(this, k.nev + " eltávolítva!", Toast.LENGTH_SHORT).show();
                            return true;

                        } else if (id == R.id.menu_torles) {
                            new AlertDialog.Builder(this)
                                    .setTitle("Törlés")
                                    .setMessage("Biztosan törlöd: " + k.nev + "?")
                                    .setPositiveButton("Törlés", (dialog, which) -> {
                                        mindenKaja.remove(k);
                                        mentesJSON(mindenKaja);
                                        szures(aktivisKategoria);
                                    })
                                    .setNegativeButton("Mégse", null)
                                    .show();
                            return true;

                        } else if (id == R.id.menu_szerkesztes) {
                            Intent intent = new Intent(this, AddCaloriesActivity.class);
                            intent.putExtra("szerkesztes", true);
                            intent.putExtra("szerkesztesIndex", mindenKaja.indexOf(k));
                            intent.putExtra("nev", k.nev);
                            intent.putExtra("kcal", k.kcal);
                            intent.putExtra("feherje", k.feherje);
                            intent.putExtra("szenhidrat", k.szenhidrat);
                            intent.putExtra("zsir", k.zsir);
                            startActivity(intent);
                            return true;


                        } else if (id == R.id.menu_hozzaadas_maskepp) {
                            Intent intent = new Intent(this, AddCaloriesActivity.class);
                            intent.putExtra("from_library", true);
                            intent.putExtra("maskepp", true);
                            intent.putExtra("nev", k.nev);
                            intent.putExtra("kcal", k.kcal);
                            intent.putExtra("feherje", k.feherje);
                            intent.putExtra("szenhidrat", k.szenhidrat);
                            intent.putExtra("zsir", k.zsir);
                            startActivity(intent);
                            return true;
                        }
                        return false;
                    });

                    popup.show();
                });

                container.addView(kajaSor);
            }
        }
    }

    public void mentesJSON(List<Kaja> lista) {
        JSONArray jsonArray = new JSONArray();
        for (Kaja k : lista) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("nev", k.nev);
                obj.put("kcal", k.kcal);
                obj.put("feherje",    String.valueOf(k.feherje));   // String!
                obj.put("szenhidrat", String.valueOf(k.szenhidrat));
                obj.put("zsir",       String.valueOf(k.zsir));
                obj.put("tag", k.tag);
                jsonArray.put(obj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        foodLibPrefs.edit().putString("kajaLista", jsonArray.toString()).apply();
    }

    public List<Kaja> betoltesJSON() {
        List<Kaja> lista = new ArrayList<>();
        String json = foodLibPrefs.getString("kajaLista", "[]");
        try {
            JSONArray jsonArray = new JSONArray(json);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                lista.add(new Kaja(
                        obj.getString("nev"),
                        obj.getInt("kcal"),
                        Float.parseFloat(obj.getString("feherje")),    // String-ből float!
                        Float.parseFloat(obj.getString("szenhidrat")),
                        Float.parseFloat(obj.getString("zsir")),
                        obj.getString("tag")
                ));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public static class Kaja {
        String nev;
        int kcal;
        float feherje, szenhidrat, zsir;
        String tag;
        int counter;

        public Kaja(String nev, int kcal, float feherje, float szenhidrat, float zsir, String tag) {
            this.nev = nev;
            this.kcal = kcal;
            this.feherje = feherje;
            this.szenhidrat = szenhidrat;
            this.zsir = zsir;
            this.tag = tag;
            this.counter = 0;
        }
    }

    private String formatMakro(float ertek) {
        if (ertek == (int) ertek) {
            return String.valueOf((int) ertek);
        } else {
            return String.valueOf(ertek);
        }
    }

}