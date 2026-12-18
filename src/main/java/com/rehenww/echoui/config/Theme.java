package com.rehenww.echoui.config;

/** Tema warna GUI EchoUI. */
public enum Theme {
    ECHO_BLUE(0xFF4FC3F7, 0xFF16394D, 0xF0141B24),
    SUNSET(0xFFFF8A65, 0xFF4D2A1E, 0xF0211716),
    MINT(0xFF69F0AE, 0xFF1B4733, 0xF0121E19),
    GRAPE(0xFFB388FF, 0xFF3A2B5C, 0xF01B1626),
    MONO(0xFFE0E0E0, 0xFF3A3A3A, 0xF0181818);

    public static final int TEXT = 0xFFEAF0F6;
    public static final int DIM = 0xFF8E9BAA;
    public static final int TRACK = 0xFF2B3440;
    public static final int DANGER = 0xFFFF6B6B;

    public final int accent;
    public final int accentDark;
    public final int panel;

    Theme(int accent, int accentDark, int panel) {
        this.accent = accent;
        this.accentDark = accentDark;
        this.panel = panel;
    }

    public String translationKey() {
        return "echoui.theme." + name().toLowerCase();
    }
}
