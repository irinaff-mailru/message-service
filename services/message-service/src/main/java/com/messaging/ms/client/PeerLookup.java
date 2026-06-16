package com.messaging.ms.client;

import java.util.Optional;

/** Поиск инстанса онлайн-получателя (Connection Manager). Реализации: REST и gRPC. */
public interface PeerLookup {

    /** @return instanceId, если пользователь онлайн, иначе empty */
    Optional<String> lookup(String userId);
}
