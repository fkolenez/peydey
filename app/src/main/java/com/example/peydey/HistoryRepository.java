package com.example.peydey;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

final class HistoryRepository {
    static List<BreakEntry> converterLista(JSONArray rows) throws JSONException {
        List<BreakEntry> entries = new ArrayList<>();
        for (int index = 0; index < rows.length(); index++) {
            entries.add(converterPausa(rows.getJSONObject(index)));
        }
        return entries;
    }

    static BreakEntry converterPausa(JSONObject row) throws JSONException {
        return new BreakEntry(row.getLong("id"), row.getLong("userId"), row.getString("category"),
                row.getString("startedAt"), row.getInt("durationSec"), row.getDouble("calculatedValue"));
    }

    static JSONObject novaPausa(long userId, String category, String startedAt, int durationSec) throws JSONException {
        return new JSONObject().put("userId", userId).put("category", category)
                .put("startedAt", startedAt).put("durationSec", durationSec);
    }

    static JSONObject alteracoes(BreakEntry original, String category, String startedAt, int seconds) throws JSONException {
        JSONObject changes = new JSONObject();
        if (!category.equals(original.getCategory())) changes.put("category", category);
        if (!startedAt.equals(original.getStartedAt())) changes.put("startedAt", startedAt);
        if (seconds != original.getDurationSec()) changes.put("durationSec", seconds);
        return changes;
    }
}
