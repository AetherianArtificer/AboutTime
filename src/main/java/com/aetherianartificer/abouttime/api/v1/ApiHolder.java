package com.aetherianartificer.abouttime.api.v1;

public final class ApiHolder {
    private static volatile AboutTimeApiV1 instance;

    private ApiHolder() {}

    public static AboutTimeApiV1 get() {
        AboutTimeApiV1 current = instance;
        if (current == null) {
            throw new IllegalStateException("AboutTimeApiV1 is not initialized yet");
        }
        return current;
    }

    public static void bind(AboutTimeApiV1 impl) {
        instance = impl;
    }
}
