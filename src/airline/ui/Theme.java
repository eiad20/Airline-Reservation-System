package airline.ui;

/**
 * Color palettes for live theme testing across the Airline Reservation System.
 */
public enum Theme {

    NAVY_GOLD(
            "Navy & Gold (Default)",
            false,
            "#0B1626", "#162B4D",
            "#091526",
            "#0F1D32", "#13233A", "#172A44",
            "#1E324B",
            "#D4AF37", "#0B1626",
            "#F8FAFC", "#94A3B8", "#CBD5E1"),

    FIRST_CLASS_IVORY(
            "First-Class Ivory",
            true,
            "#F6F3EC", "#EAE3D2",
            "#FFFFFF",
            "#FFFFFF", "#FAF7F0", "#F3EDE0",
            "#DDD4C0",
            "#B8922E", "#FFFFFF",
            "#111827", "#64748B", "#334155"),

    COCKPIT_EMERALD(
            "Cockpit Emerald",
            false,
            "#0A0F14", "#11222C",
            "#070B0F",
            "#0F171E", "#121A21", "#17222B",
            "#1F323E",
            "#10B981", "#052E16",
            "#F1F5F9", "#94A3B8", "#CBD5E1"),

    BURGUNDY_LOUNGE(
            "Burgundy Lounge",
            false,
            "#160B12", "#311425",
            "#11070E",
            "#1F0F19", "#26121E", "#2F1725",
            "#4A2338",
            "#E0A96D", "#160B12",
            "#FAF5EF", "#C4A8B4", "#E7D7DE"),

    NORDIC_SKY(
            "Nordic Sky",
            true,
            "#F1F5F9", "#E2E8F0",
            "#FFFFFF",
            "#FFFFFF", "#F8FAFC", "#EFF4F9",
            "#CBD5E1",
            "#1D4ED8", "#FFFFFF",
            "#0F172A", "#64748B", "#334155"),

    DESERT_GOLD(
            "Desert Gold",
            false,
            "#141210", "#2A231B",
            "#0E0C0A",
            "#1B1814", "#221E19", "#29241E",
            "#3B332A",
            "#D9A441", "#141210",
            "#F5F0E6", "#B0A392", "#D8CEBE"),

    WIZZ_AIR(
            "Wizz Air",
            false,
            "#100B38", "#2B0A4E",
            "#090624",
            "#18114A", "#21175E", "#2A1D70",
            "#3F2B8A",
            "#E6007E", "#FFFFFF",
            "#FFFFFF", "#C4B5FD", "#E9D5FF"),

    VENICE_MERINO(
            "Venice & Merino",
            true,
            "#F5EEDD", "#D8E7F5",
            "#E8F1F8",
            "#FFFFFF", "#F8F4EA", "#EAF3FA",
            "#84B3CE",
            "#16587B", "#F5EEDD",
            "#103D56", "#4F7A94", "#16587B"),

    VENICE_BLUE(
            "Venice Blue",
            false,
            "#0E3B54", "#16587B",
            "#0A2C40",
            "#134866", "#185678", "#1E658C",
            "#3B7EA1",
            "#84B3CE", "#0A2C40",
            "#F5EEDD", "#B6D3E4", "#E6DFCE");

    public final String displayName;
    public final boolean light;
    public final String bg;
    public final String bgGradientEnd;
    public final String topBar;
    public final String surface;
    public final String surfaceAlt;
    public final String surfaceAlt2;
    public final String border;
    public final String accent;
    public final String accentText;
    public final String textPrimary;
    public final String textMuted;
    public final String textNav;

    Theme(
            String displayName,
            boolean light,
            String bg, String bgGradientEnd,
            String topBar,
            String surface, String surfaceAlt, String surfaceAlt2,
            String border,
            String accent, String accentText,
            String textPrimary, String textMuted, String textNav) {
        this.displayName = displayName;
        this.light = light;
        this.bg = bg;
        this.bgGradientEnd = bgGradientEnd;
        this.topBar = topBar;
        this.surface = surface;
        this.surfaceAlt = surfaceAlt;
        this.surfaceAlt2 = surfaceAlt2;
        this.border = border;
        this.accent = accent;
        this.accentText = accentText;
        this.textPrimary = textPrimary;
        this.textMuted = textMuted;
        this.textNav = textNav;
    }

    public String rootGradientStyle() {
        return "-fx-background-color: linear-gradient(to bottom right, " + bg + ", " + bgGradientEnd + ");";
    }

    public String rootCssVariables() {
        return "-app-bg: " + bg + "; "
                + "-app-topbar: " + topBar + "; "
                + "-app-surface: " + surface + "; "
                + "-app-surface-alt: " + surfaceAlt + "; "
                + "-app-surface-alt2: " + surfaceAlt2 + "; "
                + "-app-border: " + border + "; "
                + "-app-accent: " + accent + "; "
                + "-app-accent-text: " + accentText + "; "
                + "-app-text: " + textPrimary + "; "
                + "-app-text-muted: " + textMuted + ";";
    }

    @Override
    public String toString() {
        return displayName;
    }
}
