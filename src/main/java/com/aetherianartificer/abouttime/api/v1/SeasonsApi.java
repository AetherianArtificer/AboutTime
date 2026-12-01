package com.aetherianartificer.abouttime.api.v1;

import com.aetherianartificer.abouttime.api.v1.model.SeasonSnapshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** Authoritative seasonal clock reads and pluggable provider registration (higher priority wins). */
public interface SeasonsApi {

    Optional<SeasonSnapshot> current(ServerLevel level);

    Optional<SeasonSnapshot> current(MinecraftServer server);

    Optional<String> seasonId(MinecraftServer server);

    List<String> providerIds();

    Subscription registerProvider(String sourceId, int priority, Function<ServerLevel, Optional<SeasonSnapshot>> provider);
}
