package com.gt30pro.launcher;

/** Only running clocks are shown; if both run, the most recently started wins. */
final class HomeActiveClock {
    static String choose(boolean timerRunning, boolean stopwatchRunning, String latest) {
        if (timerRunning && stopwatchRunning) return "stopwatch".equals(latest) ? "stopwatch" : "timer";
        if (timerRunning) return "timer";
        if (stopwatchRunning) return "stopwatch";
        return "";
    }
}
