package com.caesar.enums;

/** Execution semantics of a task. BATCH is used for warehouse jobs; STREAM is used for long-running SQL jobs. */
public enum ExecutionMode {
    BATCH("batch"),
    STREAM("stream");

    private final String key;

    ExecutionMode(String key) { this.key = key; }

    public String getKey() { return key; }

    public static ExecutionMode fromKey(String key) {
        for (ExecutionMode mode : values()) {
            if (mode.key.equalsIgnoreCase(key)) return mode;
        }
        throw new IllegalArgumentException("Unknown execution mode: " + key);
    }
}
