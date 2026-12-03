package dao;

import model.app_user;

import java.math.BigDecimal;

public record user_response(
        Integer id,
        String name,
        String email,
        BigDecimal monthlySalary,
        BigDecimal monthlyHours
) {
    public static user_response from(app_user user) {
        return new user_response(user.getId(), user.getName(), user.getEmail(),
                user.getMonthlySalary(), user.getMonthlyHours());
    }
}
