package com.example.peydey;

import org.json.JSONException;
import org.json.JSONObject;
import java.math.BigDecimal;

final class UserDao {
    static JSONObject login(String email, String password) throws JSONException {
        return new JSONObject().put("email", email).put("password", password);
    }

    static JSONObject cadastro(String name, String email, String password, String salary, String hours)
            throws JSONException {
        JSONObject body = login(email, password).put("name", name);
        if (!salary.isEmpty()) body.put("monthlySalary", new BigDecimal(salary.replace(',', '.')));
        if (!hours.isEmpty()) body.put("monthlyHours", new BigDecimal(hours.replace(',', '.')));
        return body;
    }
}
