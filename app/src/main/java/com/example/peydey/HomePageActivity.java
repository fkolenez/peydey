package com.example.peydey;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HomePageActivity extends ApiActivity {

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home_page);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        sessionManager = SessionManager.getInstance(this);

        NavbarHelper.setup(this, R.id.nav_home);

        ImageView btnProfile = findViewById(R.id.ic_profile);
        if (btnProfile != null) {
            btnProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        }

        TextView label_text_menu = findViewById(R.id.label_text_menu);
        if (label_text_menu != null) {
            label_text_menu.setText(getFormattedDate());
        }

        // Configura ouvintes dos botões "+" de cada categoria
        ImageButton btnAddCoffee = findViewById(R.id.btn_add_coffe);
        ImageButton btnAddPop = findViewById(R.id.btn_add_pop);
        ImageButton btnAddChat = findViewById(R.id.btn_add_chat);

        if (btnAddCoffee != null) {
            btnAddCoffee.setOnClickListener(v -> showAddBreakEntryModal("Café"));
        }
        if (btnAddPop != null) {
            btnAddPop.setOnClickListener(v -> showAddBreakEntryModal("Cagada remunerada"));
        }
        if (btnAddChat != null) {
            btnAddChat.setOnClickListener(v -> showAddBreakEntryModal("Conversinha paralela"));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshTotals();
    }

    private void refreshTotals() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        api.listarPausas(sessionManager.getUserId(), entries -> {
            String[] categories = {"Café", "Cagada remunerada", "Conversinha paralela"};
            int[] labels = {R.id.label_earned_today_coffe, R.id.label_earned_today_pop, R.id.label_earned_today_chat};
            double total = 0;
            for (int index = 0; index < categories.length; index++) {
                int count = 0;
                double amount = 0;
                for (BreakEntry entry : entries) {
                    if (entry.getStartedAt().startsWith(today) && categories[index].equals(entry.getCategory())) {
                        count++;
                        amount += entry.getCalculatedValue();
                    }
                }
                total += amount;
                ((TextView) findViewById(labels[index])).setText(String.format(Locale.getDefault(), "%dx hoje · R$ %.2f", count, amount));
            }
            ((TextView) findViewById(R.id.label_amount_earned)).setText(String.format(Locale.getDefault(), "R$ %.2f", total));
            ((TextView) findViewById(R.id.label_hourly_rate)).setText(String.format(Locale.getDefault(), "Valor/hora · R$ %.2f",
                    sessionManager.getMonthlySalary() / sessionManager.getMonthlyHours()));
        }, this::mostrarErro);
    }

    private void showAddBreakEntryModal(String categoryName) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_break_entry, null);
        builder.setView(view);

        TextView txtCategoryTitle = view.findViewById(R.id.txt_modal_category_title);
        TextView txtUserInfo = view.findViewById(R.id.txt_modal_user_info);
        EditText editStartedAt = view.findViewById(R.id.edit_modal_started_at);
        EditText editMinutes = view.findViewById(R.id.edit_modal_minutes);
        EditText editSeconds = view.findViewById(R.id.edit_modal_seconds);
        TextView txtCalculatedValue = view.findViewById(R.id.txt_modal_calculated_value);

        txtCategoryTitle.setText("Categoria: " + categoryName);

        // Recupera o ID e nome do usuáırio diretamente da SESSÃO (SessionManager)
        long currentUserId = sessionManager.getUserId();
        txtUserInfo.setText(String.format(Locale.getDefault(), "Usuário da Sessão: %s (ID: %d)", sessionManager.getUserName(), currentUserId));

        // Data/Hora padrão de iníıcio (started_at ISO format)
        SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        Date now = new Date();
        editStartedAt.setText(isoFormat.format(now));

        // Listener para recalcular o valor ganho em tempo real
        TextWatcher calculationWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateCalculatedValue(editMinutes, editSeconds, txtCalculatedValue);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        editMinutes.addTextChangedListener(calculationWatcher);
        editSeconds.addTextChangedListener(calculationWatcher);

        updateCalculatedValue(editMinutes, editSeconds, txtCalculatedValue);

        builder.setPositiveButton("Salvar", (dialog, which) -> {
            String startedAtStr = editStartedAt.getText().toString().trim();
            String minStr = editMinutes.getText().toString().trim();
            String secStr = editSeconds.getText().toString().trim();

            int durationSec = durationSeconds(minStr, secStr);

            if (durationSec <= 0) {
                Toast.makeText(this, "A duração deve ser maior que 0 segundos!", Toast.LENGTH_SHORT).show();
                return;
            }

            api.criarPausa(currentUserId, categoryName, startedAtStr, durationSec, saved -> {
                refreshTotals();
                Toast.makeText(this, "Pausa registrada", Toast.LENGTH_SHORT).show();
            }, this::mostrarErro);
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    private void updateCalculatedValue(EditText editMin, EditText editSec, TextView txtResult) {
        String minStr = editMin.getText().toString().trim();
        String secStr = editSec.getText().toString().trim();

        int totalSec = durationSeconds(minStr, secStr);

        double value = calculateBreakValue(totalSec);
        txtResult.setText(String.format(Locale.getDefault(), "R$: %.2f", value));
    }

    private int durationSeconds(String minutes, String seconds) {
        try {
            long total = (minutes.isEmpty() ? 0L : Integer.parseInt(minutes)) * 60
                    + (seconds.isEmpty() ? 0 : Integer.parseInt(seconds));
            return total > 0 && total <= Integer.MAX_VALUE ? (int) total : 0;
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    private double calculateBreakValue(int durationSec) {
        double salary = sessionManager.getMonthlySalary();
        double hours = sessionManager.getMonthlyHours();
        double hourlyRate = salary / hours;
        double secondRate = hourlyRate / 3600.0;
        return secondRate * durationSec;
    }

    public static String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"));
        return sdf.format(new Date());
    }
}
