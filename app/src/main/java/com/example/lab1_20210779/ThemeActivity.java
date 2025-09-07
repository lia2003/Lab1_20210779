package com.example.lab1_20210779;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import com.example.lab1_20210779.databinding.ActivityThemeBinding;

public class ThemeActivity extends AppCompatActivity {
    private ActivityThemeBinding binding;
    private String player;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityThemeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // App Bar con botón ←
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // 1) Recibir el nombre que envió MainActivity
        player = getIntent().getStringExtra("playerName");
        binding.tvSaludo.setText("Bienvenido, " + (player == null ? "" : player));

        // 2) Al pulsar un botón, abrir GameActivity con la temática elegida
        View.OnClickListener go = v -> {
            String theme = (v.getId() == R.id.btnRedes) ? "REDES"
                    : (v.getId() == R.id.btnCiber) ? "CIBER"
                    : "FIBRA";
            Intent i = new Intent(this, GameActivity.class);
            i.putExtra("playerName", player);
            i.putExtra("theme", theme);
            startActivity(i);
        };
        binding.btnRedes.setOnClickListener(go);
        binding.btnCiber.setOnClickListener(go);
        binding.btnFibra.setOnClickListener(go);
    }

    // Manejar el ← del App Bar (volver a Inicio)
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
