package com.gt30pro.launcher;

import java.util.Locale;
import java.util.regex.Pattern;

/** A deliberately simple display heuristic, not emotion or sentiment detection. */
final class VoiceExpression {
    private static final Pattern SAD=Pattern.compile("(^|[^\\p{L}])(sedih|berduka|meninggal|kehilangan|duka|berkabung)([^\\p{L}]|$)");
    private static final Pattern HAPPY=Pattern.compile("(^|[^\\p{L}])(senang|gembira|bahagia|selamat|terima kasih|hore)([^\\p{L}]|$)");
    private VoiceExpression() { }
    static String fromText(String value) {
        String text=value==null?"":value.toLowerCase(Locale.ROOT);
        if(SAD.matcher(text).find())return "sad";
        if(HAPPY.matcher(text).find())return "happy";
        if(text.contains("?"))return "thinking";
        return "neutral";
    }
}
