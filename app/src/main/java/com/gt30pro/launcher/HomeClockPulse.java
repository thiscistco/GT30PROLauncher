package com.gt30pro.launcher;

/** A five-second rounded-line sweep; negative phase means reduced motion. */
final class HomeClockPulse {
    static float position(float phase) {
        if (phase < 0f) return 0f;
        return (phase % 5f) / 5f;
    }
    static float intensity(float phase) {
        if (phase < 0f) return 1f;
        float p=position(phase);
        if (p < .1f) return p * 10f;
        if (p > .9f) return (1f-p) * 10f;
        return 1f;
    }
    private HomeClockPulse() { }
}
