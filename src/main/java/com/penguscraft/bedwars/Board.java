package com.penguscraft.bedwars;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.List;

public class Board {
    private static final String[] ENT = new String[15];

    static {
        for (int i = 0; i < 15; i++) ENT[i] = "§" + Integer.toHexString(i) + "§r";
    }

    private final Scoreboard sb;
    private final Objective obj;

    public Board(Player p) {
        sb = Bukkit.getScoreboardManager().getNewScoreboard();
        obj = sb.registerNewObjective("bw", "dummy", Util.c("§e§lBED WARS"));
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        p.setScoreboard(sb);
    }

    public void set(List<String> lines) {
        int n = Math.min(lines.size(), 15);
        for (int i = 0; i < 15; i++) {
            Team t = sb.getTeam("l" + i);
            if (i < n) {
                if (t == null) {
                    t = sb.registerNewTeam("l" + i);
                    t.addEntry(ENT[i]);
                }
                t.prefix(Util.c(lines.get(i)));
                obj.getScore(ENT[i]).setScore(n - i);
            } else if (t != null) {
                sb.resetScores(ENT[i]);
                t.unregister();
            }
        }
    }

    public void remove(Player p) {
        p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }
}
