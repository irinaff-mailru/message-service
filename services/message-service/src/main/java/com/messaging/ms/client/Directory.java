package com.messaging.ms.client;

import java.util.List;

/** Состав групп и подписчики каналов (Groups &amp; Channels). Реализации: REST и gRPC. */
public interface Directory {

    List<String> getGroupUsers(String groupId);

    List<String> getChannelSubscribers(String channelId);
}
