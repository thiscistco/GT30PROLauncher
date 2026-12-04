package com.gt30pro.launcher;

/** The same themed colors used by the green approve and red cancel eyes. */
final class VoiceFaceColors {
    private VoiceFaceColors() {}
    static int input(boolean dark){return dark?0xFF64956D:0xFF355D40;}
    static int inputText(){return 0xFFFFFFFF;}
    static int reply(boolean dark){return dark?0xFFA85E62:0xFF803C40;}
    /** Readable red for answers painted inside the black mouth. */
    static int replyText(boolean dark){return dark?0xFFF0A0A4:0xFFE08084;}
}
