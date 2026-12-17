package de.blockphone.client;

/** Die 20 Handyfarben. */
public final class PhoneColors {
    private PhoneColors() {}

    public record Col(String name, int rgb) {
        public int argb() { return 0xFF000000 | rgb; }
    }

    public static final Col[] ALL = {
            new Col("Grün", 0x5E7C16),
            new Col("Blau", 0x3C44AA),
            new Col("Schwarz", 0x1D1D21),
            new Col("Rot", 0xB02E26),
            new Col("Weiß", 0xE9ECEC),
            new Col("Orange", 0xF9801D),
            new Col("Magenta", 0xC74EBD),
            new Col("Hellblau", 0x3AB3DA),
            new Col("Gelb", 0xFED83D),
            new Col("Hellgrün", 0x80C71F),
            new Col("Rosa", 0xF38BAA),
            new Col("Grau", 0x474F52),
            new Col("Hellgrau", 0x9D9D97),
            new Col("Türkis", 0x169C9C),
            new Col("Lila", 0x8932B8),
            new Col("Braun", 0x835432),
            new Col("Gold", 0xF5B921),
            new Col("Diamant", 0x4AEDD9),
            new Col("Smaragd", 0x17B54A),
            new Col("Netherit", 0x4D494D),
    };

    public static Col current() {
        return ALL[PhoneConfig.get().color];
    }
}
