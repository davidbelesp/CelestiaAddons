package com.celestiaaddons.smp.data;

import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ScoreboardProcessor {

    private static long lastChecked = 0;

    public record CelestiaStats(String job, double coins, int kills, int deaths, String region) {}

    public static void parseSidebar() {

        if (System.currentTimeMillis() - lastChecked < 10000) return;
        lastChecked = System.currentTimeMillis();

        List<String> lines = getSidebarLines();

        String job = "Unknown";
        double coins = 0.0;
        int kills = 0;
        int deaths = 0;
        String region = "Unknown";

        Pattern coinsPattern = Pattern.compile("COINS:\\s*([\\d,.]+)");
        Pattern jobPattern = Pattern.compile("JOB:\\s*(.+)");
        Pattern killsPattern = Pattern.compile("KILLS:\\s*(\\d+)");
        Pattern deathsPattern = Pattern.compile("DEATHS:\\s*(\\d+)");
        Pattern regionPattern = Pattern.compile("REGION:\\s*(.+)");

        for (String line : lines) {
            String cleanLine = line.replaceAll("§[0-9a-fk-or]", "").trim();

            Matcher mCoins = coinsPattern.matcher(cleanLine);
            if (mCoins.find()) {
                coins = Double.parseDouble(mCoins.group(1).replace(",", ""));
            }

            Matcher mJob = jobPattern.matcher(cleanLine);
            if (mJob.find()) job = mJob.group(1);

            Matcher mKills = killsPattern.matcher(cleanLine);
            if (mKills.find()) kills = Integer.parseInt(mKills.group(1));

            Matcher mDeaths = deathsPattern.matcher(cleanLine);
            if (mDeaths.find()) deaths = Integer.parseInt(mDeaths.group(1));

            Matcher mRegion = regionPattern.matcher(cleanLine);
            if (mRegion.find()) region = mRegion.group(1);
        }

        CelestiaStats stats = new CelestiaStats(job, coins, kills, deaths, region);
        SmpData.setupData(stats);
    }

    private static List<String> getSidebarLines() {
        List<String> lines = new ArrayList<>();
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return lines;

        Scoreboard scoreboard = client.level.getScoreboard();
        Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);

        if (objective == null) return lines;

        List<PlayerScoreEntry> entries = new ArrayList<>(scoreboard.listPlayerScores(objective));

        entries.sort(Comparator.comparingInt(PlayerScoreEntry::value).reversed());

        for (PlayerScoreEntry entry : entries) {
            String ownerName = entry.owner();
            PlayerTeam team = scoreboard.getPlayersTeam(ownerName);

            StringBuilder text = new StringBuilder();
            if (team != null) {
                text.append(team.getPlayerPrefix().getString());
                text.append(ownerName);
                text.append(team.getPlayerSuffix().getString());
            } else {
                text.append(ownerName);
            }

            lines.add(text.toString());
        }

        return lines;
    }

    public static void printDebugData(net.minecraft.commands.CommandSourceStack source) {
        CelestiaStats stats = new CelestiaStats(SmpData.getJob(), SmpData.getCoins(), 0, 0, "");

        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Celestia Stats:"), false);
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Job: " + stats.job()), false);
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Coins: " + stats.coins()), false);
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Kills: " + stats.kills()), false);
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Deaths: " + stats.deaths()), false);
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal("Region: " + stats.region()), false);

    }

}
