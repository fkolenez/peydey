package dao;

import model.break_entry;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

public record break_entry_response(
        Integer id,
        int userId,
        String category,
        String startedAt,
        int durationSec,
        BigDecimal calculatedValue
) {
    public static break_entry_response from(break_entry entry) {
        return new break_entry_response(entry.getId(), entry.getUserId(), entry.getCategory().getLabel(),
                entry.getStartedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                entry.getDurationSec(), entry.getCalculatedValue());
    }
}
