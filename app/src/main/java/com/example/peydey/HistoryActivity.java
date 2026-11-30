package com.example.peydey;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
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
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity implements HistoryAdapter.OnRecordActionListener {

    private static final int PAGE_SIZE = 4;
    private int currentPage = 1;

    private HistoryRepository repository;
    private HistoryAdapter adapter;

    private RecyclerView recyclerView;
    private TextView txtEmptyHistory;
    private TextView txtPageIndicator;
    private Button btnPrevPage;
    private Button btnNextPage;

    private final String[] CATEGORIES = {"Cafés", "Cagada remunerada", "Conversinha paralela"};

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

        repository = HistoryRepository.getInstance();

        recyclerView = findViewById(R.id.recycler_view_history);
        txtEmptyHistory = findViewById(R.id.txt_empty_history);
        txtPageIndicator = findViewById(R.id.txt_page_indicator);
        btnPrevPage = findViewById(R.id.btn_prev_page);
        btnNextPage = findViewById(R.id.btn_next_page);
        Button btnAddRecord = findViewById(R.id.btn_add_record);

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
            int totalPages = repository.getTotalPages(PAGE_SIZE);
            if (currentPage < totalPages) {
                currentPage++;
                loadPageData();
            }
        });

        if (btnAddRecord != null) {
            btnAddRecord.setOnClickListener(v -> showRecordFormDialog(null));
        }

        loadPageData();
    }

    private void loadPageData() {
        int totalPages = repository.getTotalPages(PAGE_SIZE);
        if (currentPage > totalPages && totalPages > 0) {
            currentPage = totalPages;
        } else if (currentPage < 1) {
            currentPage = 1;
        }

        List<HistoryRecord> records = repository.getPaginatedRecords(currentPage, PAGE_SIZE);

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

    private void showRecordFormDialog(HistoryRecord recordToEdit) {
        boolean isEditing = recordToEdit != null;

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(isEditing ? "Editar Registro" : "Novo Registro");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_record_form, null);
        builder.setView(view);

        AutoCompleteTextView spinCategory = view.findViewById(R.id.edit_dialog_category);
        EditText editDate = view.findViewById(R.id.edit_dialog_date);
        EditText editTimeSpent = view.findViewById(R.id.edit_dialog_time);
        EditText editMoney = view.findViewById(R.id.edit_dialog_money);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, CATEGORIES);
        spinCategory.setAdapter(categoryAdapter);

        if (isEditing) {
            spinCategory.setText(recordToEdit.getCategory(), false);
            editDate.setText(recordToEdit.getDate());
            editTimeSpent.setText(recordToEdit.getTimeSpent());
            editMoney.setText(String.valueOf(recordToEdit.getMoneyEarned()));
        } else {
            spinCategory.setText(CATEGORIES[0], false);
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            editDate.setText(sdf.format(new Date()));
            editTimeSpent.setText("15m 00s");
            editMoney.setText("5.00");
        }

        builder.setPositiveButton(isEditing ? "Salvar" : "Adicionar", (dialog, which) -> {
            String category = spinCategory.getText().toString().trim();
            String dateStr = editDate.getText().toString().trim();
            String timeStr = editTimeSpent.getText().toString().trim();
            String moneyStr = editMoney.getText().toString().trim();

            if (TextUtils.isEmpty(category) || TextUtils.isEmpty(dateStr) || TextUtils.isEmpty(timeStr) || TextUtils.isEmpty(moneyStr)) {
                Toast.makeText(this, "Preencha todos os campos!", Toast.LENGTH_SHORT).show();
                return;
            }

            double moneyValue;
            try {
                moneyValue = Double.parseDouble(moneyStr.replace(",", "."));
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Valor monetário inválido!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (isEditing) {
                recordToEdit.setCategory(category);
                recordToEdit.setDate(dateStr);
                recordToEdit.setTimeSpent(timeStr);
                recordToEdit.setMoneyEarned(moneyValue);
                repository.updateRecord(recordToEdit);
                Toast.makeText(this, "Registro atualizado!", Toast.LENGTH_SHORT).show();
            } else {
                HistoryRecord newRecord = new HistoryRecord(null, category, dateStr, timeStr, moneyValue);
                repository.addRecord(newRecord);
                currentPage = 1; // Volta para a primeira página ao adicionar novo
                Toast.makeText(this, "Registro adicionado!", Toast.LENGTH_SHORT).show();
            }

            loadPageData();
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    @Override
    public void onEdit(HistoryRecord record) {
        showRecordFormDialog(record);
    }

    @Override
    public void onDelete(HistoryRecord record) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir Registro")
                .setMessage("Deseja realmente excluir este registro de " + record.getCategory() + "?")
                .setPositiveButton("Excluir", (dialog, which) -> {
                    repository.deleteRecord(record.getId());
                    Toast.makeText(this, "Registro excluído!", Toast.LENGTH_SHORT).show();
                    loadPageData();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
