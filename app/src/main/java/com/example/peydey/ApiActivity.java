package com.example.peydey;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

abstract class ApiActivity extends AppCompatActivity {
    protected ApiClient api;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        api = new ApiClient(this);
    }

    protected void mostrarErro(String mensagem) {
        Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        api.cancelarPendentes();
        super.onDestroy();
    }
}
