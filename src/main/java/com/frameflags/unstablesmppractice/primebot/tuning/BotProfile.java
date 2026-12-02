package com.frameflags.unstablesmppractice.primebot.tuning;

import com.frameflags.unstablesmppractice.primebot.decision.PlaystyleProfile;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One complete bot tuning profile: decision weights plus execution noise.
 */
public record BotProfile(String id,
                         PlaystyleProfile playstyle,
                         HumanizationSettings humanization,
                         boolean bcAttack) {

    public static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_./-]+");

    public BotProfile(String id,
                      PlaystyleProfile playstyle,
                      HumanizationSettings humanization) {
        this(id, playstyle, humanization, false);
    }

    public BotProfile {
        if (id == null || id.isBlank() || !ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException(
                    "profile id must match " + ID_PATTERN.pattern() + ": " + id);
        }
        Objects.requireNonNull(playstyle, "playstyle");
        Objects.requireNonNull(humanization, "humanization");
    }

    public static BotProfile of(String id) {
        return new BotProfile(id, PlaystyleProfile.defaults(), HumanizationSettings.perfect());
    }

    @Override
    public String toString() {
        return "BotProfile{id='" + id + "', humanization=" + humanization.describe() + '}';
    }
}
