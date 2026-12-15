package com.uxplima.shop.application.port;

import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.ItemSignature;

public interface Signatures {

    ItemSignature of(ItemDefinition definition);
}
