package net.modcrafters.minecraft.hearthlib.season;

// A third of a season: early, mid or late. Seasons mods split their year this way (Serene Seasons' SubSeason).
public enum SubSeason {
    EARLY_SPRING(Season.SPRING, true),
    MID_SPRING(Season.SPRING, false),
    LATE_SPRING(Season.SPRING, false),
    EARLY_SUMMER(Season.SUMMER, true),
    MID_SUMMER(Season.SUMMER, false),
    LATE_SUMMER(Season.SUMMER, false),
    EARLY_AUTUMN(Season.AUTUMN, true),
    MID_AUTUMN(Season.AUTUMN, false),
    LATE_AUTUMN(Season.AUTUMN, false),
    EARLY_WINTER(Season.WINTER, true),
    MID_WINTER(Season.WINTER, false),
    LATE_WINTER(Season.WINTER, false);

    private final Season season;
    private final boolean early;

    SubSeason(Season season, boolean early) {
        this.season = season;
        this.early = early;
    }

    public Season season() {
        return season;
    }

    public boolean early() {
        return early;
    }
}
