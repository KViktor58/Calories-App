package com.example.calories;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.widget.CalendarView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONException;
import org.json.JSONObject;

public class LogActivity extends AppCompatActivity {

    private SharedPreferences naploPrefs;
    private LinearLayout adatContainer;
    private CalendarView calendarView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_log);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        naploPrefs = getSharedPreferences("NaploPrefs", MODE_PRIVATE);
        adatContainer = findViewById(R.id.logContainer);
        calendarView = findViewById(R.id.calendarView);

        // Vissza gomb
        ImageButton btnBack = findViewById(R.id.backMainButton3);
        btnBack.setOnClickListener(v -> finish());

        // Alapból a mai napot mutatja
        String maiDatum = new java.text.SimpleDateFormat(
                "yyyyMMdd", java.util.Locale.getDefault()).format(new java.util.Date());
        mutatNapotAdatait(maiDatum);

        // Naptárra kattintás
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            // A month 0-tól indul, ezért +1
            String datum = String.format(java.util.Locale.getDefault(),
                    "%04d%02d%02d", year, month + 1, dayOfMonth);
            mutatNapotAdatait(datum);
        });
    }

    private void mutatNapotAdatait(String datum) {
        adatContainer.removeAllViews();

        // Dátum formázása megjelenítéshez (20260308 → 2026.03.08)
        String datumMegjelenites = datum.substring(0, 4) + "."
                + datum.substring(4, 6) + "."
                + datum.substring(6, 8);

        String mentettAdat = naploPrefs.getString(datum, null);

        if (mentettAdat == null) {
            // Nincs adat erre a napra
            TextView tv = new TextView(this);
            tv.setText(datumMegjelenites + "\n\nEzen a napon nincs rögzített adat.");
            tv.setTextSize(16);
            tv.setPadding(32, 32, 32, 32);
            adatContainer.addView(tv);
            return;
        }

        try {
            JSONObject napObj = new JSONObject(mentettAdat);

            int kcal     = napObj.getInt("kcal");
            float prot = (float) napObj.getDouble("prot");
            float carb = (float) napObj.getDouble("carb");
            float fat  = (float) napObj.getDouble("fat");
            int kcalCel  = napObj.getInt("kcalCel");
            int protCel  = napObj.getInt("protCel");
            int carbCel  = napObj.getInt("carbCel");
            int fatCel   = napObj.getInt("fatCel");

            SpannableStringBuilder sb = new SpannableStringBuilder();
            sb.append(datumMegjelenites + "\n\n");
            sb.append("Kalória:     ");
            appendColoredLine(sb, kcal + " kcal",      " / " + kcalCel + " kcal\n", kcal > kcalCel);
            sb.append("Fehérje:    ");
            appendColoredLine(sb, (int) prot + " g",   " / " + protCel + " g\n",    (int) prot > protCel);
            sb.append("Szénhidrát: ");
            appendColoredLine(sb, (int) carb + " g",   " / " + carbCel + " g\n",    (int) carb > carbCel);
            sb.append("Zsír:           ");
            appendColoredLine(sb, (int) fat  + " g",   " / " + fatCel  + " g",      (int) fat  > fatCel);

            TextView tv = new TextView(this);
            tv.setText(sb);
            tv.setTextSize(16);
            tv.setPadding(32, 32, 32, 32);
            adatContainer.addView(tv);

        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void appendColoredLine(SpannableStringBuilder sb, String coloredPart, String normalPart, boolean isOver) {
        int start = sb.length();
        sb.append(coloredPart);
        int color = isOver
                ? getColor(android.R.color.holo_red_light)
                : getColor(android.R.color.holo_green_light);
        sb.setSpan(new ForegroundColorSpan(color), start, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(normalPart);
    }

    private String formatMakro(float ertek) {
        if (ertek == (int) ertek) {
            return String.valueOf((int) ertek);
        } else {
            return String.valueOf(ertek);
        }
    }
}