package com.frameflags.unstablesmppractice;

/** Fight types available in the mod. */
public enum FightType {
    LAW_FIGHT("Law Fight", "Fight against the LAW soldiers from Unstable SMP."),
    NULL_FIGHT("Null Fight", "Fight against Null and his minions.");

    public final String displayName;
    public final String description;

    FightType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public static FightType fromId(int id) {
        FightType[] vals = values();
        if (id < 0 || id >= vals.length) return LAW_FIGHT;
        return vals[id];
    }
}
