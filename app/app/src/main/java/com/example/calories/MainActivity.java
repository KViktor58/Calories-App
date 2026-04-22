package com.example.calories;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {

    private SharedPreferences kajaPrefs;
    private SharedPreferences foodPrefs;
    private TextView tvGoal;
    private TextView tvProt;
    private TextView tvCarb;
    private TextView tvFat;
    private ProgressBar mainBar;
    private ProgressBar protBar;
    private ProgressBar carbBar;
    private ProgressBar fatBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        kajaPrefs = getSharedPreferences("KajaPrefs", MODE_PRIVATE);
        foodPrefs = getSharedPreferences("FoodPrefs", MODE_PRIVATE);

        napiResetEllenorzes();

        tvGoal = findViewById(R.id.textView11);
        tvProt = findViewById(R.id.textView15);
        tvCarb = findViewById(R.id.textView16);
        tvFat  = findViewById(R.id.textView17);
        mainBar = findViewById(R.id.progressBar);
        protBar = findViewById(R.id.progressBar2);
        carbBar = findViewById(R.id.progressBar3);
        fatBar  = findViewById(R.id.progressBar4);

        ImageButton goalButton      = findViewById(R.id.GoalButton);
        ImageButton btnProfile      = findViewById(R.id.profileButton);
        ImageButton btnAddCalories  = findViewById(R.id.addCaloriesButton);
        ImageButton btnFoodLibrary  = findViewById(R.id.foodLibraryButton);
        ImageButton btnLog          = findViewById(R.id.logButton);
        ImageButton btnAddExcercise = findViewById(R.id.addExcerciseButton);

        frissitKijelzot();

        goalButton.setOnClickListener(v -> celBeallitasDialog());
        btnAddExcercise.setOnClickListener(v -> kaloriahozzaadasDialog());
        btnProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        btnAddCalories.setOnClickListener(v -> startActivity(new Intent(this, AddCaloriesActivity.class)));
        btnFoodLibrary.setOnClickListener(v -> startActivity(new Intent(this, FoodLibraryActivity.class)));
        btnLog.setOnClickListener(v -> startActivity(new Intent(this, LogActivity.class)));

        frissitListat();
    }

    @Override
    protected void onResume() {
        super.onResume();
        frissitKijelzot();
        frissitListat(); // ← ez hiányzott!
    }

    private void frissitKijelzot() {
        int currentKcal   = kajaPrefs.getInt("jelenlegiKcal", 0);
        float currentProt = getFloatSafely("jelenlegiProt");
        float currentCarb = getFloatSafely("jelenlegiCarb");
        float currentFat  = getFloatSafely("jelenlegiFat");
        int goalKcal      = kajaPrefs.getInt("napiCel", 2000);
        int goalProt      = kajaPrefs.getInt("feherjeCel", 0);
        int goalCarb      = kajaPrefs.getInt("szenhidratCel", 0);
        int goalFat       = kajaPrefs.getInt("zsirCel", 0);

        setColoredText(tvGoal, currentKcal + " kcal", " / " + goalKcal + " kcal", currentKcal > goalKcal);
        setColoredText(tvProt, (int) currentProt + " g", " / " + goalProt + " g", (int) currentProt > goalProt);
        setColoredText(tvCarb, (int) currentCarb + " g", " / " + goalCarb + " g", (int) currentCarb > goalCarb);
        setColoredText(tvFat,  (int) currentFat  + " g", " / " + goalFat  + " g", (int) currentFat  > goalFat);

        mainBar.setProgressDrawable(getDrawable(currentKcal > goalKcal
                ? R.drawable.custom_progress_bar_red
                : R.drawable.custom_progress_bar));
        mainBar.setMax(goalKcal);
        mainBar.setProgress(currentKcal);

        protBar.setMax(goalProt);
        protBar.setProgress((int) currentProt);
        setBarColor(protBar, (int) currentProt, goalProt);

        carbBar.setMax(goalCarb);
        carbBar.setProgress((int) currentCarb);
        setBarColor(carbBar, (int) currentCarb, goalCarb);

        fatBar.setMax(goalFat);
        fatBar.setProgress((int) currentFat);
        setBarColor(fatBar, (int) currentFat, goalFat);
    }

    private void frissitListat() {
        LinearLayout container = findViewById(R.id.mainContainer);
        if (container == null) return;
        container.removeAllViews();

        SharedPreferences napiKajakPrefs = getSharedPreferences("NapiKajak", MODE_PRIVATE);
        String json = napiKajakPrefs.getString("lista", "[]");
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                String nev      = obj.getString("nev");
                int kcal        = obj.getInt("kcal");
                float feherje   = Float.parseFloat(obj.getString("feherje"));
                float szenhidrat = Float.parseFloat(obj.getString("szenhidrat"));
                float zsir      = Float.parseFloat(obj.getString("zsir"));

                View cardView = getLayoutInflater().inflate(R.layout.item_food_card, container, false);
                TextView header = cardView.findViewById(R.id.cardHeader);
                header.setText(nev + " - " + kcal + " kcal");
                TextView details = cardView.findViewById(R.id.cardDetails);
                details.setText("F: " + formatMakro(feherje) + "g | SZ: " + formatMakro(szenhidrat) + "g | ZS: " + formatMakro(zsir) + "g");

                // Felesleges elemek elrejtése
                View btnMenu = cardView.findViewById(R.id.imageOptionsButton);
                if (btnMenu != null) btnMenu.setVisibility(View.GONE);
                View counterIcon = cardView.findViewById(R.id.counterIcon);
                if (counterIcon != null) counterIcon.setVisibility(View.GONE);
                View counterText = cardView.findViewById(R.id.counterTextView);
                if (counterText != null) counterText.setVisibility(View.GONE);

                cardView.setOnLongClickListener(v -> {
                    new AlertDialog.Builder(this)
                            .setTitle("Eltávolítás")
                            .setMessage("Eltávolítod ezt a tételt a mai listából?")
                            .setPositiveButton("Igen", (dialog, which) -> {
                                kajaPrefs.edit()
                                        .putInt("jelenlegiKcal",   Math.max(0, kajaPrefs.getInt("jelenlegiKcal", 0) - kcal))
                                        .putFloat("jelenlegiProt", Math.max(0, kajaPrefs.getFloat("jelenlegiProt", 0) - feherje))
                                        .putFloat("jelenlegiCarb", Math.max(0, kajaPrefs.getFloat("jelenlegiCarb", 0) - szenhidrat))
                                        .putFloat("jelenlegiFat",  Math.max(0, kajaPrefs.getFloat("jelenlegiFat", 0) - zsir))
                                        .apply();

                                SharedPreferences counterPrefs = getSharedPreferences("CounterPrefs", MODE_PRIVATE);
                                int jelenlegiCounter = counterPrefs.getInt("counter_" + nev, 0);
                                if (jelenlegiCounter > 0) {
                                    counterPrefs.edit().putInt("counter_" + nev, jelenlegiCounter - 1).apply();
                                }

                                napiKajaEltavolit(this, nev);
                                frissitKijelzot();
                                frissitListat();
                            })
                            .setNegativeButton("Mégse", null)
                            .show();
                    return true;
                });

                container.addView(cardView);
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    // Statikus metódusok más Activity-kből való híváshoz
    public static void napiKajaHozzaad(Context context, String nev, int kcal, float feherje, float szenhidrat, float zsir) {
        SharedPreferences napiKajakPrefs = context.getSharedPreferences("NapiKajak", Context.MODE_PRIVATE);
        String json = napiKajakPrefs.getString("lista", "[]");
        try {
            JSONArray array = new JSONArray(json);
            JSONObject obj = new JSONObject();
            obj.put("nev", nev);
            obj.put("kcal", kcal);
            obj.put("feherje", String.valueOf(feherje));
            obj.put("szenhidrat", String.valueOf(szenhidrat));
            obj.put("zsir", String.valueOf(zsir));
            array.put(obj);
            napiKajakPrefs.edit().putString("lista", array.toString()).apply();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }




    public static void napiKajaEltavolit(Context context, String nev) {
        SharedPreferences napiKajakPrefs = context.getSharedPreferences("NapiKajak", Context.MODE_PRIVATE);
        String json = napiKajakPrefs.getString("lista", "[]");
        try {
            JSONArray array = new JSONArray(json);
            JSONArray ujArray = new JSONArray();
            int utolsoIndex = -1;
            for (int i = 0; i < array.length(); i++) {
                if (array.getJSONObject(i).getString("nev").equals(nev)) {
                    utolsoIndex = i;
                }
            }
            for (int i = 0; i < array.length(); i++) {
                if (i == utolsoIndex) {
                    utolsoIndex = -1; // csak egyszer hagyjuk ki
                } else {
                    ujArray.put(array.getJSONObject(i));
                }
            }
            napiKajakPrefs.edit().putString("lista", ujArray.toString()).apply();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void celBeallitasDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_edit_goals, null);
        EditText editKcal    = dialogView.findViewById(R.id.editKcal);
        EditText editProtein = dialogView.findViewById(R.id.editProtein);
        EditText editCarbs   = dialogView.findViewById(R.id.editCarbs);
        EditText editFat     = dialogView.findViewById(R.id.editFat);

        editKcal.setText(String.valueOf(kajaPrefs.getInt("napiCel", 2000)));
        editProtein.setText(String.valueOf(kajaPrefs.getInt("feherjeCel", 0)));
        editCarbs.setText(String.valueOf(kajaPrefs.getInt("szenhidratCel", 0)));
        editFat.setText(String.valueOf(kajaPrefs.getInt("zsirCel", 0)));

        new AlertDialog.Builder(this)
                .setTitle("Napi célok szerkesztése")
                .setView(dialogView)
                .setPositiveButton("Mentés", (dialog, which) -> {
                    kajaPrefs.edit()
                            .putInt("napiCel", getIntFromEditText(editKcal, 2000))
                            .putInt("feherjeCel", getIntFromEditText(editProtein, 0))
                            .putInt("szenhidratCel", getIntFromEditText(editCarbs, 0))
                            .putInt("zsirCel", getIntFromEditText(editFat, 0))
                            .apply();
                    frissitKijelzot();
                })
                .setNegativeButton("Mégse", null)
                .show();
    }

    private void kaloriahozzaadasDialog() {
        final EditText input = new EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        input.setHint("Pl. 350");

        new AlertDialog.Builder(this)
                .setTitle("Kalóriaszám csökkentése edzéssel")
                .setMessage("Mennyi kalóriát égetett ma?")
                .setView(input)
                .setPositiveButton("Mentés", (dialog, which) -> {
                    String ertek = input.getText().toString();
                    if (!ertek.isEmpty()) {
                        int ujCurrent = kajaPrefs.getInt("jelenlegiKcal", 0) - Integer.parseInt(ertek);
                        kajaPrefs.edit().putInt("jelenlegiKcal", ujCurrent).apply();
                        frissitKijelzot();
                    }
                })
                .setNegativeButton("Mégse", null)
                .show();
    }

    private void napiResetEllenorzes() {
        String maiDatum = new java.text.SimpleDateFormat(
                "yyyyMMdd", java.util.Locale.getDefault()).format(new java.util.Date());

        if (!maiDatum.equals(kajaPrefs.getString("utolsoDatum", ""))) {
            String utolsoDatum = kajaPrefs.getString("utolsoDatum", "");
            if (!utolsoDatum.isEmpty()) {
                SharedPreferences naploPrefs = getSharedPreferences("NaploPrefs", MODE_PRIVATE);
                try {
                    JSONObject napObj = new JSONObject();
                    napObj.put("kcal",    kajaPrefs.getInt("jelenlegiKcal", 0));
                    napObj.put("prot",    getFloatSafely("jelenlegiProt"));
                    napObj.put("carb",    getFloatSafely("jelenlegiCarb"));
                    napObj.put("fat",     getFloatSafely("jelenlegiFat"));
                    napObj.put("kcalCel", kajaPrefs.getInt("napiCel", 2000));
                    napObj.put("protCel", kajaPrefs.getInt("feherjeCel", 0));
                    napObj.put("carbCel", kajaPrefs.getInt("szenhidratCel", 0));
                    napObj.put("fatCel",  kajaPrefs.getInt("zsirCel", 0));
                    naploPrefs.edit().putString(utolsoDatum, napObj.toString()).apply();
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }

            // Minden nullázás egyszerre
            getSharedPreferences("CounterPrefs", MODE_PRIVATE).edit().clear().apply();
            getSharedPreferences("NapiKajak", MODE_PRIVATE).edit().putString("lista", "[]").apply();

            kajaPrefs.edit()
                    .putInt("jelenlegiKcal",   0)
                    .putFloat("jelenlegiProt", 0)
                    .putFloat("jelenlegiCarb", 0)
                    .putFloat("jelenlegiFat",  0)
                    .putString("utolsoDatum", maiDatum)
                    .apply();
        }
    }

    private float getFloatSafely(String key) {
        try {
            return kajaPrefs.getFloat(key, 0f);
        } catch (ClassCastException e) {
            int regi = kajaPrefs.getInt(key, 0);
            kajaPrefs.edit().remove(key).apply();
            kajaPrefs.edit().putFloat(key, (float) regi).apply();
            return (float) regi;
        }
    }

    private void setColoredText(TextView tv, String coloredPart, String normalPart, boolean isOver) {
        SpannableString spannable = new SpannableString(coloredPart + normalPart);
        int color = isOver
                ? getColor(android.R.color.holo_red_light)
                : getColor(android.R.color.holo_green_light);
        spannable.setSpan(new ForegroundColorSpan(color), 0, coloredPart.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        tv.setText(spannable);
    }

    private void setBarColor(ProgressBar bar, int current, int goal) {
        int color = current > goal
                ? getColor(android.R.color.holo_red_light)
                : getColor(android.R.color.holo_green_light);
        bar.getProgressDrawable().setColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN);
    }

    private int getIntFromEditText(EditText et, int defaultVal) {
        String s = et.getText().toString();
        return s.isEmpty() ? defaultVal : Integer.parseInt(s);
    }

    private String formatMakro(float ertek) {
        return ertek == (int) ertek ? String.valueOf((int) ertek) : String.valueOf(ertek);
    }
}