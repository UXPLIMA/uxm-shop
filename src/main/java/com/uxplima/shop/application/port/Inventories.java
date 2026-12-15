package com.uxplima.shop.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.StoredItem;

public interface Inventories {

    Optional<StoredItem> inHand(UUID player);

    List<StoredItem> contentsOf(UUID player);

    int count(UUID player, ItemSignature item, com.uxplima.shop.domain.MatchMode match);

    boolean take(UUID player, ItemSignature item, com.uxplima.shop.domain.MatchMode match, int quantity);

    boolean hasRoomFor(UUID player, ItemDefinition item, int quantity);

    boolean give(UUID player, ItemDefinition item, int quantity);

    boolean giveStored(UUID player, StoredItem item, int quantity);

    boolean hasRoomForStored(UUID player, StoredItem item, int quantity);

    boolean takeStored(UUID player, StoredItem item, com.uxplima.shop.domain.MatchMode match, int quantity);
}
