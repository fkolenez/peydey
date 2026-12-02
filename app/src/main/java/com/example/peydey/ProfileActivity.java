package com.example.peydey;

import android.os.Bundle;
import android.widget.TextView;
import java.util.Locale;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ProfileActivity extends ApiActivity {

    private static final long CAFFEINE_MG_PER_COFFEE = 110;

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

        NavbarHelper.setup(this, 0);
        SessionManager session = SessionManager.getInstance(this);
        showText(R.id.label_profile_name, session.getUserName());
        showText(R.id.value_caffeine, "—");
        findViewById(R.id.achievements_bagdes).setVisibility(android.view.View.GONE);
        api.listarPausas(session.getUserId(), entries -> {
            int coffees = 0, conversations = 0, bathroom = 0;
            long seconds = 0;
            double amount = 0;
            for (BreakEntry entry : entries) {
                switch (entry.getCategory()) {
                    case "Café": coffees++; break;
                    case "Conversinha paralela": conversations++; break;
                    case "Cagada remunerada": bathroom++; break;
                }
                seconds += entry.getDurationSec();
                amount += entry.getCalculatedValue();
            }
            showText(R.id.value_paid_breaks, String.valueOf(bathroom));
            showText(R.id.value_conversations, String.valueOf(conversations));
            showText(R.id.value_coffees, String.valueOf(coffees));
            showText(R.id.value_caffeine, (coffees * CAFFEINE_MG_PER_COFFEE) + " mg");
            showText(R.id.value_money, String.format(Locale.getDefault(), "R$ %.2f", amount));
            showText(R.id.value_time, String.format(Locale.getDefault(), "%dh %dm %ds",
                    seconds / 3600, seconds / 60 % 60, seconds % 60));
        }, this::mostrarErro);

        android.widget.TextView label_text_menu = findViewById(R.id.label_text_menu);
        if (label_text_menu != null) {
            label_text_menu.setText(HomePageActivity.getFormattedDate());
        }
    }
    private void showText(int id, String text) {
        ((TextView) findViewById(id)).setText(text);
    }
}
