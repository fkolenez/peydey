package com.example.peydey;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME = "PeyDeyApiSession";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_USER_NAME = "userName";
    private static final String KEY_USER_EMAIL = "userEmail";
    private static final String KEY_MONTHLY_SALARY = "monthlySalary";
    private static final String KEY_MONTHLY_HOURS = "monthlyHours";

    private static SessionManager instance;
    private final SharedPreferences pref;
    private final SharedPreferences.Editor editor;

    private SessionManager(Context context) {
        pref = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();

    }

    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context);
        }
        return instance;
    }

    public void createSession(long userId, String name, String email, double monthlySalary, double monthlyHours) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putLong(KEY_USER_ID, userId);
        editor.putString(KEY_USER_NAME, name);
        editor.putString(KEY_USER_EMAIL, email);
        editor.putFloat(KEY_MONTHLY_SALARY, (float) monthlySalary);
        editor.putFloat(KEY_MONTHLY_HOURS, (float) monthlyHours);
        editor.apply();
    }

    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public long getUserId() {
        return pref.getLong(KEY_USER_ID, 0);
    }

    public String getUserName() {
        return pref.getString(KEY_USER_NAME, "");
    }

    public String getUserEmail() {
        return pref.getString(KEY_USER_EMAIL, "");
    }

    public double getMonthlySalary() {
        return pref.getFloat(KEY_MONTHLY_SALARY, 0f);
    }

    public double getMonthlyHours() {
        return pref.getFloat(KEY_MONTHLY_HOURS, 176.0f);
    }

    public void logout() {
        editor.clear();
        editor.apply();
    }
}
