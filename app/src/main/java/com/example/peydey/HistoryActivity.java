package com.example.peydey;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class HistoryActivity extends ApiActivity implements HistoryAdapter.OnRecordActionListener {

    private static final int PAGE_SIZE = 4;
    private int currentPage = 1;

    private List<BreakEntry> entries = new java.util.ArrayList<>();
    private HistoryAdapter adapter;

    private RecyclerView recyclerView;
    private TextView txtEmptyHistory;
    private TextView txtPageIndicator;
    private Button btnPrevPage;
    private Button btnNextPage;

    private final String[] CATEGORIES = {"Café", "Cagada remunerada", "Conversinha paralela"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_history);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        NavbarHelper.setup(this, R.id.nav_history);

        ImageView btnProfile = findViewById(R.id.ic_profile);
        if (btnProfile != null) {
            btnProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        }

        TextView label_text_menu = findViewById(R.id.label_text_menu);
        if (label_text_menu != null) {
            label_text_menu.setText(HomePageActivity.getFormattedDate());
        }



        recyclerView = findViewById(R.id.recycler_view_history);
        txtEmptyHistory = findViewById(R.id.txt_empty_history);
        txtPageIndicator = findViewById(R.id.txt_page_indicator);
        btnPrevPage = findViewById(R.id.btn_prev_page);
        btnNextPage = findViewById(R.id.btn_next_page);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HistoryAdapter(this);
        recyclerView.setAdapter(adapter);

        btnPrevPage.setOnClickListener(v -> {
            if (currentPage > 1) {
                currentPage--;
                loadPageData();
            }
        });

        btnNextPage.setOnClickListener(v -> {
            int totalPages = Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
            if (currentPage < totalPages) {
                currentPage++;
                loadPageData();
            }
        });

        loadPageData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        long userId = SessionManager.getInstance(this).getUserId();
        api.listarPausas(userId, rows -> {
            entries = rows;
            loadPageData();
        }, this::mostrarErro);
    }

    private void loadPageData() {
        int totalPages = Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        if (currentPage > totalPages && totalPages > 0) {
            currentPage = totalPages;
        } else if (currentPage < 1) {
            currentPage = 1;
        }

        int offset = (currentPage - 1) * PAGE_SIZE;
        List<BreakEntry> records = entries.subList(offset, Math.min(offset + PAGE_SIZE, entries.size()));

        if (records.isEmpty()) {
            txtEmptyHistory.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            txtEmptyHistory.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            adapter.setRecords(records);
        }

        txtPageIndicator.setText(String.format(Locale.getDefault(), "Página %d de %d", currentPage, Math.max(totalPages, 1)));
        btnPrevPage.setEnabled(currentPage > 1);
        btnNextPage.setEnabled(currentPage < totalPages);

        btnPrevPage.setAlpha(currentPage > 1 ? 1.0f : 0.4f);
        btnNextPage.setAlpha(currentPage < totalPages ? 1.0f : 0.4f);
    }

    private void showRecordFormDialog(BreakEntry recordToEdit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Editar Registro");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_record_form, null);
        builder.setView(view);

        AutoCompleteTextView spinCategory = view.findViewById(R.id.edit_dialog_category);
        EditText editDate = view.findViewById(R.id.edit_dialog_date);
        EditText editTimeSpent = view.findViewById(R.id.edit_dialog_time);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, CATEGORIES);
        spinCategory.setAdapter(categoryAdapter);

        spinCategory.setText(recordToEdit.getCategory(), false);
        editDate.setText(recordToEdit.getStartedAt());
        editTimeSpent.setText(String.valueOf(recordToEdit.getDurationSec()));

        builder.setPositiveButton("Salvar", (dialog, which) -> {
            String category = spinCategory.getText().toString().trim();
            String startedAt = editDate.getText().toString().trim();
            int seconds;
            try {
                seconds = Integer.parseInt(editTimeSpent.getText().toString().trim());
                if (seconds <= 0) throw new NumberFormatException();
            } catch (NumberFormatException error) {
                Toast.makeText(this, "Informe a duração em segundos inteiros positivos", Toast.LENGTH_SHORT).show();
                return;
            }
            api.atualizarPausa(recordToEdit, category, startedAt, seconds, saved -> reload(), this::mostrarErro);
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    @Override
    public void onEdit(BreakEntry record) {
        showRecordFormDialog(record);
    }

    @Override
    public void onDelete(BreakEntry record) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir Registro")
                .setMessage("Deseja realmente excluir este registro de " + record.getCategory() + "?")
                .setPositiveButton("Excluir", (dialog, which) -> {
                    api.excluirPausa(record.getId(), ignored -> reload(), this::mostrarErro);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
