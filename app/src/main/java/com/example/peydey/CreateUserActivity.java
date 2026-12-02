package com.example.peydey;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class CreateUserActivity extends ApiActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_create_user);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        EditText name = findViewById(R.id.nome_completo);
        EditText email = findViewById(R.id.create_user_email);
        EditText password = findViewById(R.id.create_user_password);
        EditText confirmation = findViewById(R.id.create_user_password_confirm);
        EditText salary = findViewById(R.id.monthly_salary);
        EditText hours = findViewById(R.id.monthly_hours);
        findViewById(R.id.btn_sing_up).setOnClickListener(view -> {
            String secret = password.getText().toString();
            String fullName = name.getText().toString().trim();
            String address = email.getText().toString().trim();
            if (!secret.contentEquals(confirmation.getText())) {
                confirmation.setError("As senhas devem ser iguais");
                return;
            }
            String monthlySalary = salary.getText().toString().trim();
            String monthlyHours = hours.getText().toString().trim();
            api.criarUsuario(fullName, address, secret, monthlySalary, monthlyHours, user -> {
                Toast.makeText(this, "Conta criada. Entre com seu e-mail.", Toast.LENGTH_SHORT).show();
                finish();
            }, this::mostrarErro);
        });

        TextView redirect_login = findViewById(R.id.label_redirect_to_login);
        redirect_login.setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(intent);
        });
    }
}
