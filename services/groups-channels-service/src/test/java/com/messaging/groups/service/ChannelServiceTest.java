package com.messaging.groups.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import com.messaging.common.web.ResourceNotFoundException;
import com.messaging.groups.api.model.Channel;
import com.messaging.groups.api.model.ChannelSubscription;
import com.messaging.groups.api.model.CreateChannelRequest;
import com.messaging.groups.domain.ChannelDocument;
import com.messaging.groups.domain.ChannelSubscriberDocument;
import com.messaging.groups.mapper.ChannelMapperImpl;
import com.messaging.groups.repository.ChannelRepository;
import com.messaging.groups.repository.ChannelSubscriberRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChannelServiceTest {

    @Mock
    private ChannelRepository channelRepository;
    @Mock
    private ChannelSubscriberRepository subscriberRepository;
    @Spy
    private ChannelMapperImpl mapper;

    @InjectMocks
    private ChannelService service;

    @Test
    void createChannelGeneratesUrlAndSubscribesOwner() {
        when(channelRepository.save(any(ChannelDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(subscriberRepository.existsByChannelIdAndUserId(anyString(), anyString())).thenReturn(false);

        Channel channel = service.createChannel(new CreateChannelRequest().name("Daily News").ownerId("alice"));

        assertThat(channel.getChannelId()).isNotBlank();
        assertThat(channel.getChannelUrl()).startsWith("daily-news-");
        verify(subscriberRepository).save(any(ChannelSubscriberDocument.class));
    }

    @Test
    void joinChannelIsIdempotent() {
        when(channelRepository.existsById("c1")).thenReturn(true);
        when(subscriberRepository.existsByChannelIdAndUserId("c1", "bob")).thenReturn(true);

        ChannelSubscription subscription = service.joinChannel("c1", "bob");

        assertThat(subscription.getChannelId()).isEqualTo("c1");
        assertThat(subscription.getUserId()).isEqualTo("bob");
        verify(subscriberRepository, never()).save(any());
    }

    @Test
    void joinChannelThrowsWhenChannelMissing() {
        when(channelRepository.existsById("missing")).thenReturn(false);

        assertThatThrownBy(() -> service.joinChannel("missing", "bob"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getChannelSubscribersReturnsUserIds() {
        when(channelRepository.existsById("c1")).thenReturn(true);
        when(subscriberRepository.findByChannelId("c1")).thenReturn(List.of(
                subscriber("c1", "alice"), subscriber("c1", "bob")));

        assertThat(service.getChannelSubscribers("c1")).containsExactly("alice", "bob");
    }

    private ChannelSubscriberDocument subscriber(String channelId, String userId) {
        ChannelSubscriberDocument s = new ChannelSubscriberDocument();
        s.setChannelId(channelId);
        s.setUserId(userId);
        return s;
    }
}
