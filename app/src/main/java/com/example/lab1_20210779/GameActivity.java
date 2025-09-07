package com.example.lab1_20210779;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.lab1_20210779.databinding.ActivityGameBinding;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;

/**
 * Pantalla del juego del ahorcado.
 * - Genera teclado A–Z dinámico
 * - Maneja lógica de aciertos/errores y dibujo de partes
 * - Lleva racha para entregar comodines
 * - Guarda/restaura estado en rotación
 * - Envía resultados a StatsManager (ganó, perdió, canceló)
 */
public class GameActivity extends AppCompatActivity {

    // ViewBinding para acceder a las vistas declaradas en activity_game.xml
    private ActivityGameBinding binding;

    // ---------------------- Estado del juego ----------------------
    private String player;                 // nombre del jugador
    private String theme;                  // temática elegida
    private String word;                   // palabra objetivo (en MAYÚSCULAS)
    private char[] shown;                  // representación mostrada: p.ej. "H _ O L A"
    private final HashSet<Character> used = new HashSet<>();  // letras ya usadas
    private int wrong = 0;                 // cantidad de fallos (0..6)
    private int streak = 0;                // racha de aciertos consecutivos
    private int jokers = 0;                // comodines disponibles
    private long startMs;                  // timestamp de inicio de la partida
    private boolean finished = false;      // si la partida terminó
    private final Random rnd = new Random();

    // Palabras por temática (en MAYÚSCULAS; puedes editarlas a tu gusto)
    private static final String[] WORDS_RED = {"ROUTER","TRAMA","ETHERNET","ARP","PAQUETE","SWITCH"};
    private static final String[] WORDS_CIB = {"PROXY","HASH","XSS","MALWARE","TOKEN","PHISHING"};
    private static final String[] WORDS_FIB = {"PRISMA","NODO","LATENCIA","ONT","OLT","PON"};

    // Claves para guardar/restaurar estado en rotación
    private static final String K_WORD   = "k_word";
    private static final String K_SHOWN  = "k_shown";
    private static final String K_USED   = "k_used";
    private static final String K_WRONG  = "k_wrong";
    private static final String K_STREAK = "k_streak";
    private static final String K_JOKERS = "k_jokers";
    private static final String K_START  = "k_start";
    private static final String K_FIN    = "k_fin";

    // =========================== Ciclo de vida ===========================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Infla el layout con ViewBinding
        binding = ActivityGameBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Configura la Toolbar como AppBar
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        // Lee parámetros enviados desde ThemeActivity
        player = getIntent().getStringExtra("playerName");
        theme  = getIntent().getStringExtra("theme");
        binding.tvTema.setText(themeTitle(theme));

        // Construye el teclado A–Z
        buildKeyboard();

        // Acción del botón de comodín ⭐
        binding.btnJoker.setOnClickListener(v -> useJoker());

        // Crea nueva partida o restaura estado tras rotación
        if (savedInstanceState == null) {
            newGame(false);
        } else {
            restoreState(savedInstanceState);
        }
    }

    // =========================== Menú AppBar ===========================
    /** Infla el menú (ícono de estadísticas en la AppBar). */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_game, menu);
        return true;
    }

    /** Maneja clics del menú y del botón Up (←). */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        // Abre la pantalla de estadísticas
        if (id == R.id.action_stats) {
            startActivity(new Intent(this, StatsActivity.class));
            return true;
        }

        // Botón Up (←): si salimos con partida activa, cuenta como "Canceló"
        if (id == android.R.id.home) {
            if (!finished) {
                int t = (int) ((System.currentTimeMillis() - startMs) / 1000);
                StatsManager.addCancel(t);
            }
            finish();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    // =========================== Lógica de juego ===========================
    /** Devuelve el título legible de la temática. */
    private String themeTitle(String t) {
        if ("REDES".equals(t)) return "Redes";
        if ("CIBER".equals(t)) return "Ciberseguridad";
        return "Fibra Óptica";
    }

    /**
     * Inicia una nueva partida.
     * @param pressedButton true si vino por presionar "Nuevo Juego" (para contar "Canceló" si había una activa).
     */
    private void newGame(boolean pressedButton) {
        // Si reinicia con una partida aún activa => "Canceló"
        if (pressedButton && !finished) {
            int t = (int) ((System.currentTimeMillis() - startMs) / 1000);
            StatsManager.addCancel(t);
        }

        // Resetea estado
        wrong = 0;
        finished = false;
        used.clear();
        streak = 0;

        // Nueva palabra y representación mostrada
        word = pickRandom();
        shown = new char[word.length()];
        Arrays.fill(shown, '_');
        updateWord();

        // Marca inicio de partida
        startMs = System.currentTimeMillis();
        StatsManager.playerName = player;
        StatsManager.startIfNeeded(player); // inicializa sesión si aún no existía

        // UI: oculta partes, habilita teclado, refresca comodín
        setPartsVisibility(View.GONE);
        enableAllKeys(true);
        updateJokerUi();

        // Texto del botón y su acción
        binding.btnNuevo.setText("Nuevo Juego");
        binding.btnNuevo.setOnClickListener(v -> newGame(true));
    }

    /** Elige una palabra aleatoria según la temática. */
    private String pickRandom() {
        String[] arr = "REDES".equals(theme) ? WORDS_RED
                : "CIBER".equals(theme) ? WORDS_CIB
                : WORDS_FIB;
        return arr[rnd.nextInt(arr.length)];
    }

    /** Construye el teclado A–Z con MaterialButton y GridLayout dinámico. */
    private void buildKeyboard() {
        binding.gridLetters.removeAllViews();
        binding.gridLetters.setColumnCount(6); // 6 columnas visibles

        for (char c = 'A'; c <= 'Z'; c++) {
            final char ch = c;

            // Botón estilo outlined de Material
            MaterialButton b = new MaterialButton(
                    this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            b.setText(String.valueOf(ch));
            b.setTextSize(16);

            // Quita mínimos del botón para que el grid sea compacto
            b.setMinWidth(0);  b.setMinimumWidth(0);
            b.setMinHeight(0); b.setMinimumHeight(0);
            b.setInsetTop(0);  b.setInsetBottom(0);
            b.setPadding(0, dp(12), 0, dp(12));

            // LayoutParams de android.widget.GridLayout
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0; // que reparta el ancho
            lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); // peso 1 por columna
            lp.setMargins(dp(6), dp(6), dp(6), dp(6));
            b.setLayoutParams(lp);

            // Acción al pulsar la letra
            b.setOnClickListener(v -> onLetter(ch, b));

            // Añade al grid
            binding.gridLetters.addView(b);
        }
    }

    /** Convierte dp a px. */
    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    /** Habilita o deshabilita todas las teclas del grid. */
    private void enableAllKeys(boolean enable) {
        for (int i = 0; i < binding.gridLetters.getChildCount(); i++) {
            binding.gridLetters.getChildAt(i).setEnabled(enable);
        }
    }

    /** Maneja la pulsación de una letra del teclado. */
    private void onLetter(char c, View btn) {
        btn.setEnabled(false);                // deshabilita botón actual
        if (finished || used.contains(c)) return;
        used.add(c);

        // Revela coincidencias en la palabra
        boolean hit = false;
        for (int i = 0; i < word.length(); i++) {
            if (word.charAt(i) == c) {
                shown[i] = c;
                hit = true;
            }
        }

        // Aciertos suman racha; 4 aciertos => +1 comodín
        if (hit) {
            streak++;
            if (streak == 4) { jokers++; streak = 0; }
        } else {
            // Fallo: suma parte
            wrong++;
            streak = 0;
            showPart(wrong);
        }

        updateWord();
        updateJokerUi();
        checkEnd();
    }

    /** Refresca el TextView de la palabra mostrada. */
    private void updateWord() {
        StringBuilder sb = new StringBuilder();
        for (char ch : shown) sb.append(ch).append(' ');
        binding.tvPalabra.setText(sb.toString().trim());
    }

    /** Actualiza el contador de comodines y habilita/deshabilita el botón. */
    private void updateJokerUi() {
        binding.tvJoker.setText(String.format(Locale.getDefault(), "%d/%d", jokers, streak));
        binding.btnJoker.setEnabled(jokers > 0 && !finished && new String(shown).contains("_"));
    }

    /** Muestra la n-ésima parte del muñeco (1..6). */
    private void showPart(int n) {
        ImageView[] parts = {
                binding.part1Head, binding.part2Torso, binding.part3ArmR,
                binding.part4ArmL, binding.part5LegL, binding.part6LegR
        };
        if (n >= 1 && n <= 6) parts[n - 1].setVisibility(View.VISIBLE);
    }

    /** Muestra/oculta todas las partes. */
    private void setPartsVisibility(int vis) {
        binding.part1Head.setVisibility(vis);
        binding.part2Torso.setVisibility(vis);
        binding.part3ArmR.setVisibility(vis);
        binding.part4ArmL.setVisibility(vis);
        binding.part5LegL.setVisibility(vis);
        binding.part6LegR.setVisibility(vis);
    }

    /** Revela una letra concreta (usado por el comodín). */
    private void revealLetter(char ch) {
        boolean any = false;

        // Pone la letra en todas sus posiciones
        for (int i = 0; i < word.length(); i++) {
            if (word.charAt(i) == ch && shown[i] == '_') {
                shown[i] = ch;
                any = true;
            }
        }

        // Deshabilita el botón de esa letra si existe
        for (int i = 0; i < binding.gridLetters.getChildCount(); i++) {
            View v = binding.gridLetters.getChildAt(i);
            if (v instanceof MaterialButton) {
                CharSequence t = ((MaterialButton) v).getText();
                if (t != null && t.length() == 1 && t.charAt(0) == ch) {
                    v.setEnabled(false);
                    break;
                }
            }
        }

        if (any) updateWord();
    }

    /** Usa un comodín: revela aleatoriamente una letra no descubierta. */
    private void useJoker() {
        if (jokers <= 0 || finished) return;

        // Lista de posiciones aún ocultas
        ArrayList<Integer> hidden = new ArrayList<>();
        for (int i = 0; i < shown.length; i++) if (shown[i] == '_') hidden.add(i);
        if (hidden.isEmpty()) return;

        // Elige una posición y revela su letra
        int pos = hidden.get(rnd.nextInt(hidden.size()));
        char ch = word.charAt(pos);
        revealLetter(ch);

        // Consume comodín (no afecta la racha)
        jokers--;
        updateJokerUi();
        checkEnd();
    }

    /** Verifica si ganó o perdió y registra en StatsManager. */
    private void checkEnd() {
        boolean win = !(new String(shown).contains("_"));

        if (win) {
            finished = true;
            int t = (int) ((System.currentTimeMillis() - startMs) / 1000);
            binding.btnNuevo.setText("Ganó / Tiempo: " + t + "s");
            StatsManager.addResult(StatsManager.Result.GANO, t);
            enableAllKeys(false);
            updateJokerUi();
            return;
        }

        if (wrong >= 6) {
            finished = true;
            int t = (int) ((System.currentTimeMillis() - startMs) / 1000);
            binding.btnNuevo.setText("Perdió / Tiempo: " + t + "s");
            StatsManager.addResult(StatsManager.Result.PERDIO, t);
            enableAllKeys(false);
            updateJokerUi();
        }
    }

    // =========================== Rotación ===========================
    /** Guarda estado para restaurar tras rotación. */
    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(K_WORD, word);
        out.putString(K_SHOWN, new String(shown));
        out.putString(K_USED, charsToString(used));
        out.putInt(K_WRONG, wrong);
        out.putInt(K_STREAK, streak);
        out.putInt(K_JOKERS, jokers);
        out.putLong(K_START, startMs);
        out.putBoolean(K_FIN, finished);
    }

    /** Restaura estado tras rotación. */
    private void restoreState(Bundle b) {
        word     = b.getString(K_WORD);
        shown    = b.getString(K_SHOWN).toCharArray();
        used.clear();
        for (char ch : b.getString(K_USED, "").toCharArray()) used.add(ch);
        wrong    = b.getInt(K_WRONG, 0);
        streak   = b.getInt(K_STREAK, 0);
        jokers   = b.getInt(K_JOKERS, 0);
        startMs  = b.getLong(K_START, System.currentTimeMillis());
        finished = b.getBoolean(K_FIN, false);

        // Reconstruye UI acorde al estado
        updateWord();
        setPartsVisibility(View.GONE);
        for (int i = 1; i <= wrong; i++) showPart(i);

        // Reconstruye teclado y deshabilita letras ya usadas
        buildKeyboard();
        for (int i = 0; i < binding.gridLetters.getChildCount(); i++) {
            View v = binding.gridLetters.getChildAt(i);
            if (v instanceof MaterialButton) {
                char c = ((MaterialButton) v).getText().charAt(0);
                if (used.contains(c)) v.setEnabled(false);
            }
        }

        enableAllKeys(!finished);
        updateJokerUi();

        // Restablece texto/acción del botón principal
        binding.btnNuevo.setOnClickListener(v -> newGame(true));
        if (finished) {
            int t = (int) ((System.currentTimeMillis() - startMs) / 1000);
            binding.btnNuevo.setText((wrong >= 6 ? "Perdió" : "Ganó") + " / Tiempo: " + t + "s");
        } else {
            binding.btnNuevo.setText("Nuevo Juego");
        }
    }

    /** Convierte un set de caracteres a String (para guardarlo en Bundle). */
    private static String charsToString(HashSet<Character> set) {
        StringBuilder sb = new StringBuilder();
        for (char c : set) sb.append(c);
        return sb.toString();
    }
}
