package com.aetherianartificer.abouttime.api.v1;

import com.aetherianartificer.abouttime.api.v1.event.AboutTimeEvent;

import java.util.function.Consumer;

public interface EventsApi {

    <E extends AboutTimeEvent> Subscription subscribe(Class<E> type, Consumer<E> listener);
}
