package com.automodsync.common.manifest;

public enum FileSide {
    CLIENT,
    SERVER,
    BOTH,
    OPTIONAL,
    CONFIG,
    RESOURCE;

    public boolean isClientApplicable() {
        return this != SERVER;
    }

    public boolean isServerApplicable() {
        return this == SERVER || this == BOTH || this == CONFIG;
    }
}
