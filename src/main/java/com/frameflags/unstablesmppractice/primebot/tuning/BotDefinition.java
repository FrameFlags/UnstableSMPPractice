package com.frameflags.unstablesmppractice.primebot.tuning;

import java.util.regex.Pattern;

/**
 * A named composition of an existing profile, kit and optional scoreboard team.
 */
public record BotDefinition(String id, String profileId, String kitId, String team) {

    public static final Pattern TEAM_PATTERN = Pattern.compile("[A-Za-z0-9_.+-]+");

    public BotDefinition {
        if (id == null || id.isBlank() || !BotProfile.ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException(
                    "bot id must match " + BotProfile.ID_PATTERN.pattern() + ": " + id);
        }
        if (profileId == null || profileId.isBlank()
                || !BotProfile.ID_PATTERN.matcher(profileId).matches()) {
            throw new IllegalArgumentException("bot profile id is invalid: " + profileId);
        }
        if (kitId == null || kitId.isBlank()
                || !BotProfile.ID_PATTERN.matcher(kitId).matches()) {
            throw new IllegalArgumentException("bot kit id is invalid: " + kitId);
        }
        if (team != null && !TEAM_PATTERN.matcher(team).matches()) {
            throw new IllegalArgumentException("bot team is invalid: " + team);
        }
    }

    public boolean teamless() {
        return team == null;
    }
}
