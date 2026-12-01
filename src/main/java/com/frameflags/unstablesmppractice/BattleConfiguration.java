package com.frameflags.unstablesmppractice;

/** Immutable record of the user's battle selections. */
public record BattleConfiguration(FightType fightType, FightMode mode, String kitId) {
}
