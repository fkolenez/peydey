package dao;

public record break_entry_request(
        Integer userId,
        String category,
        String startedAt,
        Integer durationSec
) {
}
