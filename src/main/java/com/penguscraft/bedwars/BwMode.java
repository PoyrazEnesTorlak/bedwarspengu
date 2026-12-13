package com.penguscraft.bedwars;

public enum BwMode {
    SOLO("Solo", "1v1", 8, 1),
    DOUBLE("Double", "2v2", 8, 2),
    TEAM("Team", "4v4", 4, 4);

    public final String display, short_;
    public final int teamCount, teamSize, max;

    BwMode(String display, String short_, int teamCount, int teamSize) {
        this.display = display;
        this.short_ = short_;
        this.teamCount = teamCount;
        this.teamSize = teamSize;
        this.max = teamCount * teamSize;
    }
}
