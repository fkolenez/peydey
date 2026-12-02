package com.example.peydey;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    public interface OnRecordActionListener {
        void onEdit(BreakEntry record);
        void onDelete(BreakEntry record);
    }

    private List<BreakEntry> records = new ArrayList<>();
    private final OnRecordActionListener listener;

    public HistoryAdapter(OnRecordActionListener listener) {
        this.listener = listener;
    }

    public void setRecords(List<BreakEntry> newRecords) {
        this.records = newRecords;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history_record, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BreakEntry record = records.get(position);
        holder.txtCategory.setText(record.getCategory());
        holder.txtDate.setText("• " + record.getStartedAt().replace('T', ' '));
        holder.txtTime.setText(record.getFormattedDuration());
        holder.txtMoney.setText(String.format(java.util.Locale.getDefault(), "R$ %.2f", record.getCalculatedValue()));

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(record);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(record);
            }
        });
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtCategory, txtDate, txtTime, txtMoney;
        ImageButton btnEdit, btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtCategory = itemView.findViewById(R.id.txt_item_category);
            txtDate = itemView.findViewById(R.id.txt_item_date);
            txtTime = itemView.findViewById(R.id.txt_item_time);
            txtMoney = itemView.findViewById(R.id.txt_item_money);
            btnEdit = itemView.findViewById(R.id.btn_edit_record);
            btnDelete = itemView.findViewById(R.id.btn_delete_record);
        }
    }
}
