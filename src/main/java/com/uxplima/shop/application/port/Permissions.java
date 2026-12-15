package com.uxplima.shop.application.port;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface Permissions {

    boolean has(UUID player, String node);

    Set<String> heldOf(UUID player, Collection<String> candidates);

    int numberUnder(UUID player, String prefix, int fallback);
}
