package com.frameflags.unstablesmppractice;

/** Practice/fight types available in the mod. */
public enum FightType {
    LAW_FIGHT("Law Fight", "Unstable SMP law soldiers - SMP/NethPot practice.", "smp", "nethpot"),
    UHC_FIGHT("UHC Fight", "Classic UHC practice with UHC kits.", "uhc", "uhc"),
    MACE_FIGHT("Mace Fight", "Mace PvP practice.", "mace", "mace"),
    ELYTRA_MACE_FIGHT("Elytra Mace", "Elytra mace practice.", "elytra_mace", "elytra_mace");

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
        FightType[] vals = values();
        if (id < 0 || id >= vals.length) return LAW_FIGHT;
        return vals[id];
    }

    public String[] allowedKitIds() {
        return switch (this) {
            case LAW_FIGHT -> new String[]{"smp", "nethpot", "diamondpot", "crystal"};
            case UHC_FIGHT -> new String[]{"uhc", "diamondpot", "duelist"};
            case MACE_FIGHT -> new String[]{"mace", "elytra_mace", "smp"};
            case ELYTRA_MACE_FIGHT -> new String[]{"elytra_mace", "mace"};
        };
    }
}
