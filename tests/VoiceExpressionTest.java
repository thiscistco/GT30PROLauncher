package com.gt30pro.launcher;
public final class VoiceExpressionTest {
    static void check(String text,VoiceExpression.Kind want){VoiceExpression.Kind got=VoiceExpression.fromReply(text);if(got!=want)throw new AssertionError(text+" -> "+got+", expected "+want);}
    public static void main(String[] args){
        check("Saya senang membantu.",VoiceExpression.Kind.HAPPY);check("Turut berduka cita.",VoiceExpression.Kind.SAD);
        check("Wah, kaget!",VoiceExpression.Kind.SURPRISED);check("Penuh kasih sayang.",VoiceExpression.Kind.LOVE);check("Ia kesal.",VoiceExpression.Kind.ANGRY);
        check("Saya bingung.",VoiceExpression.Kind.CONFUSED);check("Saya heran.",VoiceExpression.Kind.WONDER);check("Saya takut.",VoiceExpression.Kind.FEAR);
        check("Saya tertawa bahagia.",VoiceExpression.Kind.LAUGH);check("Haha lucu.",VoiceExpression.Kind.LAUGH);check("Saya merasa bersalah.",VoiceExpression.Kind.GUILT);check("Saya menyesal.",VoiceExpression.Kind.GUILT);
        check("Tidak tertawa.",VoiceExpression.Kind.NEUTRAL);check("Menyesal dan tertawa.",VoiceExpression.Kind.NEUTRAL);check("Menyesal dan senang.",VoiceExpression.Kind.NEUTRAL);check("Tertawa bahagia tetapi sedih.",VoiceExpression.Kind.NEUTRAL);check("Tidak merasa bersalah.",VoiceExpression.Kind.NEUTRAL);
        check("Tidak takut.",VoiceExpression.Kind.NEUTRAL);check("Bingung dan takut.",VoiceExpression.Kind.NEUTRAL);
        check("Saya tidak senang.",VoiceExpression.Kind.NEUTRAL);check("Sedih dan senang.",VoiceExpression.Kind.NEUTRAL);
        check("Keselamatan jalan.",VoiceExpression.Kind.NEUTRAL);check("Informasi jadwal.",VoiceExpression.Kind.NEUTRAL);
        check(null,VoiceExpression.Kind.NEUTRAL);System.out.println("Reply expression cues, boundaries, negation and ambiguity OK");
    }
}
