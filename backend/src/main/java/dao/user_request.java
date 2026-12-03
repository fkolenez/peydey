package dao;

import java.math.BigDecimal;

/**
 * Corpo de POST /api/users e PUT /api/users/{id}.
 * A senha chega em texto puro e é transformada em hash (BCrypt) antes de salvar.
 */
public record user_request(
        String name,
        String email,
        String password,
        BigDecimal monthlySalary,
        BigDecimal monthlyHours
) {
}
