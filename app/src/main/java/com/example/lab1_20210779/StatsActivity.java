package com.example.lab1_20210779;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.lab1_20210779.databinding.ActivityStatsBinding;

public class StatsActivity extends AppCompatActivity {

    // Binding para acceder a los elementos del layout activity_stats.xml
    private ActivityStatsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Inicializa el binding para poder usar las vistas sin findViewById
        binding = ActivityStatsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Configura la Toolbar como ActionBar
        setSupportActionBar(binding.toolbar);

        // Activa el botón "Atrás" en la barra superior (←)
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Mostrar el nombre del jugador (lo obtiene de StatsManager)
        binding.tvJugador.setText("Jugador: " + StatsManager.playerName);

        // Mostrar la hora de inicio de sesión si existe
        long start = StatsManager.getSessionStart();
        if (start > 0) {
            binding.tvInicio.setText("Inicio: " + StatsManager.formatDateTime(start));
        }

        // Mostrar cuántas partidas jugó el usuario
        binding.tvCantidad.setText("Cantidad de partidas: " + StatsManager.getGamesCount());

        // 🔹 Mostrar la lista de partidas jugadas con un color distinto según el resultado
        binding.list.removeAllViews(); // limpia la lista antes de llenarla
        int i = 1; // contador para numerar las partidas

        for (StatsManager.Entry e : StatsManager.getEntries()) {
            // Crear dinámicamente un TextView por cada partida
            TextView tv = new TextView(this);

            // Ejemplo de texto: "Juego 1: Ganó en 20s"
            tv.setText("Juego " + (i++) + ": " + StatsManager.formatLine(e));

            // Cambiar color del texto según el resultado
            int color = (e.result == StatsManager.Result.GANO)   ? 0xFF2E7D32  // verde
                    : (e.result == StatsManager.Result.PERDIO) ? 0xFFC62828  // rojo
                    : 0xFFF9A825; // amarillo (otro estado, ej. abandonado)
            tv.setTextColor(color);

            // Agregar padding interno para que no se vea pegado
            tv.setPadding(12, 10, 12, 10);

            // Añadir el TextView al contenedor (list) en el layout
            binding.list.addView(tv);
        }
    }

    // Acción del botón de retroceso en la toolbar (←)
    @Override
    public boolean onSupportNavigateUp() {
        finish(); // cierra la actividad
        return true;
    }
}
