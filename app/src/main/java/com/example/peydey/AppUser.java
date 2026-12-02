package com.example.peydey;

import org.json.JSONException;
import org.json.JSONObject;

final class AppUser {
    final long id;
    final String name;
    final String email;
    final double monthlySalary;
    final double monthlyHours;

    AppUser(JSONObject user) throws JSONException {
        id = user.getLong("id");
        name = user.getString("name");
        email = user.getString("email");
        monthlySalary = user.getDouble("monthlySalary");
        monthlyHours = user.getDouble("monthlyHours");
    }
}
