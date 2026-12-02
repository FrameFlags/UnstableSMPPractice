package com.frameflags.unstablesmppractice.primebot.bot;

public enum BotLifecycle {

    CREATING,
    INITIALIZED,
    CONNECTING,
    ACTIVE,
    DEAD,
    RESPAWNING,
    DISCONNECTING,
    DESTROYED;

    public boolean isAlive() {
        return this == ACTIVE;
    }

    public boolean isTerminal() {
        return this == DESTROYED;
    }

    public boolean isInWorld() {
        return this == ACTIVE || this == CONNECTING;
    }
}
