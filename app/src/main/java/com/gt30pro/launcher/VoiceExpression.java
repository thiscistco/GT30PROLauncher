package com.gt30pro.launcher;

import java.util.Locale;
import java.util.regex.Pattern;

/** Simple, deterministic cues in the assistant's reply, not user emotion detection. */
final class VoiceExpression {
    enum Kind { NEUTRAL, HAPPY, SAD, SURPRISED, LOVE, ANGRY, CONFUSED, WONDER, FEAR, LAUGH, GUILT }
    private static Pattern pattern(String alternatives){
        return Pattern.compile("(?:^|[^\\p{L}\\p{N}])(?:"+alternatives+")(?:$|[^\\p{L}\\p{N}])");
    }
    private static final Pattern NEGATION=pattern("tidak|tak|bukan|jangan|kurang|belum|not|never");
    private static final Pattern LAUGHING=pattern("tertawa|tawa|terbahak|terbahak-bahak|haha|hehe|laugh|laughing");
    private static final Pattern[] CUES={
        pattern("sedih|berduka|duka|kehilangan|meninggal|sorrow|sad"),pattern("marah|kesal|geram|angry"),
        pattern("sayang|cinta|kasih sayang|love"),pattern("terkejut|kaget|mengejutkan|wow|surprised"),
        pattern("senang|gembira|bahagia|selamat|hore|asyik|happy"),
        pattern("bingung|kebingungan|confused"),pattern("heran|penasaran|wonder"),pattern("takut|ketakutan|khawatir|fear|afraid"),
        LAUGHING,pattern("bersalah|menyesal|penyesalan|guilty|remorse")};
    private static final Kind[] KINDS={Kind.SAD,Kind.ANGRY,Kind.LOVE,Kind.SURPRISED,Kind.HAPPY,Kind.CONFUSED,Kind.WONDER,Kind.FEAR,Kind.LAUGH,Kind.GUILT};
    static Kind fromReply(String value){
        if(value==null || value.isEmpty())return Kind.NEUTRAL;
        String text=value.toLowerCase(Locale.ROOT);
        // Ambiguous/negated wording is deliberately neutral rather than guessing.
        if(NEGATION.matcher(text).find())return Kind.NEUTRAL;
        Kind result=Kind.NEUTRAL;int count=0;
        // Laughing and happiness are compatible; preserve the more specific face.
        boolean laughing=LAUGHING.matcher(text).find();
        for(int i=0;i<CUES.length;i++)if(!(laughing && KINDS[i]==Kind.HAPPY) && CUES[i].matcher(text).find()){result=KINDS[i];count++;}
        return count==1?result:Kind.NEUTRAL;
    }
}
