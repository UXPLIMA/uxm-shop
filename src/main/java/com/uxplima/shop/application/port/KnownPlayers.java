package com.uxplima.shop.application.port;

import java.util.Optional;
import java.util.UUID;

public interface KnownPlayers {

    Optional<UUID> byName(String name);

    Optional<String> nameOf(UUID id);
}
