package com.aetherianartificer.abouttime.api.v1;

/** Public API entry point (v1). Guard with {@code ModList.get().isLoaded("abouttime")}. */
public interface AboutTimeApiV1 {

    static AboutTimeApiV1 get() {
        return ApiHolder.get();
    }

    int getApiVersion();

    int getApiRevision();

    CalendarApi calendar();

    TimeApi time();

    SeasonsApi seasons();

    MarkersApi markers();

    EventsApi events();

    /** Since revision 4. */
    ShiftsApi shifts();
}
