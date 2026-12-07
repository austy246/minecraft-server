package cz.minecraft.zeme.teams;

import net.minecraft.ChatFormatting;

import java.text.Normalizer;
import java.util.Locale;

/** Tymy = svetadily. */
public enum Continent {
    EVROPA("evropa", "Evropa", ChatFormatting.BLUE),
    AFRIKA("afrika", "Afrika", ChatFormatting.GOLD),
    SEVERNI_ASIE("severni_asie", "Severní Asie", ChatFormatting.AQUA),
    JIZNI_ASIE("jizni_asie", "Jižní Asie", ChatFormatting.RED),
    SEVERNI_AMERIKA("severni_amerika", "Severní Amerika", ChatFormatting.GREEN),
    JIZNI_AMERIKA("jizni_amerika", "Jižní Amerika", ChatFormatting.LIGHT_PURPLE),
    AUSTRALIE("australie", "Austrálie", ChatFormatting.YELLOW);

    public final String id;
    public final String display;
    public final ChatFormatting color;

    Continent(String id, String display, ChatFormatting color) {
        this.id = id;
        this.display = display;
        this.color = color;
    }

    /** Najde svetadil podle jmena bez ohledu na velikost pismen, diakritiku, mezery a podtrzitka. */
    public static Continent parse(String input) {
        if (input == null) {
            return null;
        }
        String s = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[\\s_-]+", "");
        for (Continent c : values()) {
            if (c.id.replace("_", "").equals(s)) {
                return c;
            }
        }
        return null;
    }
}
