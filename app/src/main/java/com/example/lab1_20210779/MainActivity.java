package com.example.lab1_20210779;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ContextMenu;
import android.view.MenuItem;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.lab1_20210779.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    // ViewBinding para acceder a las vistas del layout sin usar findViewById
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Infla el layout usando ViewBinding
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Configura la Toolbar como ActionBar (si existe en activity_main.xml)
        setSupportActionBar(binding.toolbar);

        // 1) Botón "Jugar" deshabilitado al inicio (para evitar que entren sin nombre)
        binding.btnJugar.setEnabled(false);

        // 2) Escuchar cambios en el EditText (nombre del jugador)
        //    Si hay texto, se habilita el botón "Jugar"
        binding.etNombre.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                boolean ok = s != null && s.toString().trim().length() > 0;
                binding.btnJugar.setEnabled(ok); // habilita o deshabilita el botón
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // 3) Acción al pulsar "Jugar": abrir ThemeActivity y pasar el nombre como extra
        binding.btnJugar.setOnClickListener(v -> {
            String nombre = binding.etNombre.getText().toString().trim();
            Intent i = new Intent(this, ThemeActivity.class);
            i.putExtra("playerName", nombre); // enviamos el nombre del jugador
            startActivity(i); // inicia ThemeActivity
        });

        // 4) Registrar menú contextual sobre el TextView del título
        //    (se abre manteniendo pulsado el título)
        registerForContextMenu(binding.tvTitulo);
    }

    // Inflar el menú contextual cuando se hace long click en el título
    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        if (v.getId() == binding.tvTitulo.getId()) {
            // Inflamos el menú de colores desde res/menu/menu_colores.xml
            getMenuInflater().inflate(R.menu.menu_colores, menu);
        }
    }

    // Manejar la opción seleccionada en el menú contextual
    @Override
    public boolean onContextItemSelected(MenuItem item) {
        int id = item.getItemId();

        // Cambiar color del título según la opción elegida
        if (id == R.id.color_azul) {
            binding.tvTitulo.setTextColor(Color.parseColor("#2196F3")); // Azul
            return true;
        } else if (id == R.id.color_verde) {
            binding.tvTitulo.setTextColor(Color.parseColor("#4CAF50")); // Verde
            return true;
        } else if (id == R.id.color_rojo) {
            binding.tvTitulo.setTextColor(Color.parseColor("#F44336")); // Rojo
            return true;
        }
        return super.onContextItemSelected(item);
    }
}
