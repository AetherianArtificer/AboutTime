package com.aetherianartificer.abouttime.api.impl.v1;

import com.aetherianartificer.abouttime.api.v1.AboutTimeApiV1;
import com.aetherianartificer.abouttime.api.v1.ApiHolder;
import com.aetherianartificer.abouttime.api.v1.CalendarApi;
import com.aetherianartificer.abouttime.api.v1.EventsApi;
import com.aetherianartificer.abouttime.api.v1.MarkersApi;
import com.aetherianartificer.abouttime.api.v1.SeasonsApi;
import com.aetherianartificer.abouttime.api.v1.ShiftsApi;
import com.aetherianartificer.abouttime.api.v1.TimeApi;

public final class AboutTimeApiV1Impl implements AboutTimeApiV1 {
    private static final int API_VERSION = 1;
    private static final int API_REVISION = 4;

    private final CalendarApi calendar = new CalendarApiImpl();
    private final TimeApi time = new TimeApiImpl();
    private final SeasonsApi seasons = new SeasonsApiImpl();
    private final MarkersApi markers = new MarkersApiImpl();
    private final EventsApi events = AboutTimeEvents::subscribe;
    private final ShiftsApi shifts = new ShiftsApiImpl();

    public static void install() {
        ApiHolder.bind(new AboutTimeApiV1Impl());
    }

    @Override public int getApiVersion() { return API_VERSION; }
    @Override public int getApiRevision() { return API_REVISION; }
    @Override public CalendarApi calendar() { return calendar; }
    @Override public TimeApi time() { return time; }
    @Override public SeasonsApi seasons() { return seasons; }
    @Override public MarkersApi markers() { return markers; }
    @Override public EventsApi events() { return events; }
    @Override public ShiftsApi shifts() { return shifts; }
}
