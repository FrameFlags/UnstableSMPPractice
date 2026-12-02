package com.frameflags.unstablesmppractice.primebot.bot;

import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.network.ServerPlayerEntity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BotTeamJoiner {

    private static final Logger LOGGER = LoggerFactory.getLogger("primebot");

    private BotTeamJoiner() {}

    public static String apply(ServerPlayerEntity bot, String teamName) {
        if (teamName == null || teamName.isBlank()) {
            return null;
        }

        Scoreboard scoreboard = bot.getServerWorld().getServer().getScoreboard();
        Team team = scoreboard.getTeam(teamName);
        if (team == null) {
            team = scoreboard.addTeam(teamName);
            team.setFriendlyFireAllowed(false);
            LOGGER.info("[PrimeBot] created team '{}' for bot '{}'",
                    teamName, bot.getNameForScoreboard());
        }
        scoreboard.addScoreHolderToTeam(bot.getNameForScoreboard(), team);
        return team.getName();
    }
}
