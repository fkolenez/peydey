package com.example.peydey;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class HistoryRepository {

    private static HistoryRepository instance;
    private final List<HistoryRecord> records = new ArrayList<>();

    private HistoryRepository() {
        // Dados de exemplo para paginação e testes
        records.add(new HistoryRecord(UUID.randomUUID().toString(), "Cafés", "30/11/2026", "42m 32s", 12.50));
        records.add(new HistoryRecord(UUID.randomUUID().toString(), "Cagada remunerada", "30/11/2026", "25m 10s", 8.20));
        records.add(new HistoryRecord(UUID.randomUUID().toString(), "Conversinha", "30/11/2026", "18m 45s", 6.10));
        records.add(new HistoryRecord(UUID.randomUUID().toString(), "Cafés", "29/11/2026", "15m 00s", 5.00));
        records.add(new HistoryRecord(UUID.randomUUID().toString(), "Cagada remunerada", "29/11/2026", "30m 00s", 10.00));
        records.add(new HistoryRecord(UUID.randomUUID().toString(), "Conversinha", "28/11/2026", "20m 15s", 7.50));
        records.add(new HistoryRecord(UUID.randomUUID().toString(), "Cafés", "28/11/2026", "10m 00s", 3.50));
        records.add(new HistoryRecord(UUID.randomUUID().toString(), "Cagada remunerada", "27/11/2026", "35m 20s", 11.80));
        records.add(new HistoryRecord(UUID.randomUUID().toString(), "Conversinha", "27/11/2026", "12m 00s", 4.00));
        records.add(new HistoryRecord(UUID.randomUUID().toString(), "Cafés", "26/11/2026", "50m 00s", 16.50));
    }

    public static synchronized HistoryRepository getInstance() {
        if (instance == null) {
            instance = new HistoryRepository();
        }
        return instance;
    }

    public List<HistoryRecord> getAllRecords() {
        return new ArrayList<>(records);
    }

    public List<HistoryRecord> getPaginatedRecords(int page, int pageSize) {
        int fromIndex = (page - 1) * pageSize;
        if (fromIndex >= records.size()) {
            return new ArrayList<>();
        }
        int toIndex = Math.min(fromIndex + pageSize, records.size());
        return new ArrayList<>(records.subList(fromIndex, toIndex));
    }

    public int getTotalPages(int pageSize) {
        if (records.isEmpty()) {
            return 1;
        }
        return (int) Math.ceil((double) records.size() / pageSize);
    }

    public int getTotalCount() {
        return records.size();
    }

    public void addRecord(HistoryRecord record) {
        if (record.getId() == null || record.getId().isEmpty()) {
            record.setId(UUID.randomUUID().toString());
        }
        records.add(0, record); // Adiciona no topo
    }

    public boolean updateRecord(HistoryRecord updatedRecord) {
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).getId().equals(updatedRecord.getId())) {
                records.set(i, updatedRecord);
                return true;
            }
        }
        return false;
    }

    public boolean deleteRecord(String id) {
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).getId().equals(id)) {
                records.remove(i);
                return true;
            }
        }
        return false;
    }
}
