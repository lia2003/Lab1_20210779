package com.example.lab1_20210779;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StatsManager {

    // Posibles resultados de una partida
    public enum Result { GANO, PERDIO, CANCELO }

    // Clase interna que representa una partida jugada
    public static class Entry {
        public final Result result;   // resultado (ganó, perdió o canceló)
        public final int seconds;     // duración de la partida en segundos (0 si no aplica)
        public final long whenMs;     // marca de tiempo en milisegundos cuando terminó la partida

        // Constructor de Entry
        Entry(Result r, int s, long w){
            result = r;
            seconds = s;
            whenMs = w;
        }
    }

    // Nombre del jugador actual
    public static String playerName = "";

    // Hora de inicio de la sesión en milisegundos
    private static long sessionStartMs = 0L;

    // Lista donde se guardan todas las partidas jugadas en la sesión
    private static final List<Entry> entries = new ArrayList<>();

    // Llamar cuando se inicia la primera partida de la sesión
    // Guarda el nombre del jugador y marca el inicio de la sesión si aún no estaba
    public static void startIfNeeded(String player){
        playerName = player;
        if (sessionStartMs == 0L) { // solo si aún no se inició
            sessionStartMs = System.currentTimeMillis();
        }
    }

    // Registrar un resultado (ganó o perdió) junto con la duración en segundos
    public static void addResult(Result r, int seconds){
        entries.add(new Entry(r, seconds, System.currentTimeMillis()));
    }

    // Registrar una partida cancelada
    public static void addCancel(int seconds){
        addResult(Result.CANCELO, seconds);
    }

    // Obtener todas las partidas registradas
    public static List<Entry> getEntries(){
        return entries;
    }

    // Obtener el total de partidas jugadas
    public static int getGamesCount(){
        return entries.size();
    }

    // Obtener la hora de inicio de la sesión
    public static long getSessionStart(){
        return sessionStartMs;
    }

    // Formatear una fecha/hora en texto legible
    // Ejemplo: "07/09/2025 — 04:35 PM"
    public static String formatDateTime(long ms){
        return new SimpleDateFormat("dd/MM/yyyy — hh:mm a", Locale.getDefault())
                .format(new Date(ms));
    }

    // Formatear una línea descriptiva de la partida
    // Ejemplo: "Ganó / Tiempo: 30s" o "Canceló"
    public static String formatLine(Entry e){
        String tag = e.result == Result.GANO   ? "Ganó" :
                e.result == Result.PERDIO ? "Perdió" : "Canceló";
        return e.seconds > 0
                ? (tag + " / Tiempo: " + e.seconds + "s")
                : tag;
    }
}
