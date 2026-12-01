package com.aetherianartificer.abouttime.api.impl.v1;

import com.aetherianartificer.abouttime.api.v1.event.AboutTimeEvent;
//? if neoforge {
import net.neoforged.bus.api.Event;
//?} else if forge {
/*import net.minecraftforge.eventbus.api.Event;
*///?}

public final class AboutTimeBusEvent extends Event {
    private final AboutTimeEvent payload;

    public AboutTimeBusEvent(AboutTimeEvent payload) {
        this.payload = payload;
    }

    public AboutTimeEvent payload() {
        return payload;
    }
}
