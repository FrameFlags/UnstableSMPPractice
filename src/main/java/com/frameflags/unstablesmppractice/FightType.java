package com.frameflags.unstablesmppractice;

/** Practice/fight types available in the mod. */
public enum FightType {
    LAW_FIGHT("Law Fight", "Unstable SMP law soldiers - SMP/NethPot practice.", "smp", "nethpot");

    public final String displayName;
    public final String description;
    /** Default player kit id for this practice. */
    public final String defaultKitId;
    /** Default bot kit id for this practice. */
    public final String botKitId;

    FightType(String displayName, String description, String defaultKitId, String botKitId) {
        this.displayName = displayName;
        this.description = description;
        this.defaultKitId = defaultKitId;
        this.botKitId = botKitId;
    }

    public static FightType fromId(int id) {
        return LAW_FIGHT;
    }

    public String[] allowedKitIds() {
        return new String[]{"smp", "nethpot", "diamondpot", "crystal"};
    }
}
