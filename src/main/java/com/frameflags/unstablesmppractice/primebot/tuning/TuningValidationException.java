package com.frameflags.unstablesmppractice.primebot.tuning;

/**
 * A datapack profile or kit file failed schema validation.
 */
public final class TuningValidationException extends Exception {

    public TuningValidationException(String message) {
        super(message);
    }

    public TuningValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
