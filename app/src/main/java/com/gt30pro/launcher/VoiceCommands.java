package com.gt30pro.launcher;

import java.util.Locale;

/** Narrow, explicit Indonesian voice grammar; never executes arbitrary text. */
final class VoiceCommands {
    static final int OFF=0, COMMAND=1, TYPING=2, COMBINED=3;
    static String body(int mode, String speech) {
        if (speech == null) return null;
        String value = speech.trim();
        String lower = value.toLowerCase(new Locale("id", "ID"));
        if (mode==COMMAND && (hasWord(lower,"kalender") || hasWord(lower,"set"))) return value;
        String prefix = "";
        if (mode==COMMAND && hasWord(lower,"yo")) prefix="yo";
        if (mode==TYPING) for (String candidate : new String[]{"ketik","type","input","masukkan"}) {
            if (hasWord(lower,candidate)) { prefix=candidate; break; }
        }
        if (prefix.isEmpty()) return null;
        int n=prefix.length();
        while (n<value.length() && (Character.isWhitespace(value.charAt(n)) || value.charAt(n)==',' || value.charAt(n)==':')) n++;
        return value.substring(n).trim();
    }
    static int resolve(int mode,String speech) {
        if (mode!=COMBINED) return mode;
        if (body(TYPING,speech)!=null) return TYPING;
        if (speech!=null && hasWord(speech.trim().toLowerCase(new Locale("id", "ID")),"yo")) return COMMAND;
        return OFF;
    }
    private static boolean hasWord(String value,String word) {
        if (!value.startsWith(word)) return false;
        int n=word.length();
        return value.length()==n || Character.isWhitespace(value.charAt(n)) || value.charAt(n)==',' || value.charAt(n)==':';
    }
    static String command(String text) {
        if (text == null) return "";
        String s=text.toLowerCase(new Locale("id", "ID")).trim().replaceAll("[.!?]+$", "").replaceAll("\\s+", " ");
        if (s.startsWith("buka ")) s=s.substring(5).trim();
        switch (s) {
            case "selesai": case "berhenti mendengarkan": case "matikan suara": return "stop";
            case "beranda": case "homescreen": case "home": return "home";
            case "super app": return "super";
            case "semua aplikasi": case "daftar aplikasi": return "drawer";
            case "jam": return "clock";
            case "alarm": return "alarm";
            case "jam dunia": return "world";
            case "timer": return "timer";
            case "stopwatch": return "stopwatch";
            case "kalender": return "calendar";
            case "kalender ada acara minggu ini": case "kalender acara minggu ini": return "calendar_week";
            case "set alarm": return "add_alarm";
            case "set timer": return "timer";
            case "set jam dunia": return "world";
            case "set stopwatch": return "stopwatch";
            case "cuaca": return "weather";
            case "jadwal mengajar": return "timetable";
            case "tambah acara": return "add_event";
            case "tambah alarm": return "add_alarm";
            case "hari ini": return "today";
            case "minggu berikutnya": case "bulan berikutnya": return "next_period";
            case "minggu sebelumnya": case "bulan sebelumnya": return "previous_period";
            case "mulai stopwatch": return "start_stopwatch";
            case "jeda stopwatch": return "pause_stopwatch";
            case "catat lap": return "lap";
            case "kembali": return "back";
            default: return "";
        }
    }
}
