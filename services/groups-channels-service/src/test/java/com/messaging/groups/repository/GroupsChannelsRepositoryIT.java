package com.messaging.groups.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import com.messaging.groups.domain.ChannelDocument;
import com.messaging.groups.domain.ChannelSubscriberDocument;
import com.messaging.groups.domain.GroupDocument;
import com.messaging.groups.domain.GroupParticipantDocument;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers
@ActiveProfiles("mongo")
class GroupsChannelsRepositoryIT {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
    }

    @Autowired
    private GroupStore groupRepository;
    @Autowired
    private GroupParticipantStore participantRepository;
    @Autowired
    private ChannelStore channelRepository;
    @Autowired
    private ChannelSubscriberStore subscriberRepository;

    @BeforeEach
    void clean() {
        groupRepository.deleteAll();
        participantRepository.deleteAll();
        channelRepository.deleteAll();
        subscriberRepository.deleteAll();
    }

    private GroupParticipantDocument participant(String groupId, String userId) {
        GroupParticipantDocument p = new GroupParticipantDocument();
        p.setGroupId(groupId);
        p.setUserId(userId);
        return p;
    }

    private ChannelSubscriberDocument subscriber(String channelId, String userId) {
        ChannelSubscriberDocument s = new ChannelSubscriberDocument();
        s.setChannelId(channelId);
        s.setUserId(userId);
        return s;
    }

    @Test
    void persistsAndReadsGroupWithGeneratedId() {
        GroupDocument group = new GroupDocument();
        group.setName("team");
        group.setOwnerId("alice");
        group.setTimestamp(Instant.now());

        GroupDocument saved = groupRepository.save(group);

        assertThat(saved.getId()).isNotBlank();
        assertThat(groupRepository.findById(saved.getId())).get()
                .extracting(GroupDocument::getName).isEqualTo("team");
    }

    @Test
    void findsGroupParticipantsAndUserGroups() {
        participantRepository.save(participant("g1", "alice"));
        participantRepository.save(participant("g1", "bob"));
        participantRepository.save(participant("g2", "alice"));

        assertThat(participantRepository.findByGroupId("g1"))
                .extracting(GroupParticipantDocument::getUserId)
                .containsExactlyInAnyOrder("alice", "bob");
        assertThat(participantRepository.findByUserId("alice"))
                .extracting(GroupParticipantDocument::getGroupId)
                .containsExactlyInAnyOrder("g1", "g2");
        assertThat(participantRepository.existsByGroupIdAndUserId("g1", "bob")).isTrue();
        assertThat(participantRepository.existsByGroupIdAndUserId("g2", "bob")).isFalse();
    }

    @Test
    void rejectsDuplicateGroupParticipant() {
        participantRepository.save(participant("g1", "alice"));

        assertThatThrownBy(() -> participantRepository.save(participant("g1", "alice")))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void findsChannelSubscribersAndUserChannels() {
        ChannelDocument channel = new ChannelDocument();
        channel.setName("news");
        channel.setOwnerId("alice");
        channel.setChannelUrl("news-abc");
        channel.setTimestamp(Instant.now());
        ChannelDocument savedChannel = channelRepository.save(channel);
        assertThat(savedChannel.getId()).isNotBlank();

        subscriberRepository.save(subscriber("c1", "alice"));
        subscriberRepository.save(subscriber("c1", "bob"));
        subscriberRepository.save(subscriber("c2", "bob"));

        assertThat(subscriberRepository.findByChannelId("c1"))
                .extracting(ChannelSubscriberDocument::getUserId)
                .containsExactlyInAnyOrder("alice", "bob");
        assertThat(subscriberRepository.findByUserId("bob"))
                .extracting(ChannelSubscriberDocument::getChannelId)
                .containsExactlyInAnyOrder("c1", "c2");
        assertThat(subscriberRepository.existsByChannelIdAndUserId("c1", "alice")).isTrue();
    }

    @Test
    void rejectsDuplicateChannelSubscriber() {
        subscriberRepository.save(subscriber("c1", "alice"));

        assertThatThrownBy(() -> subscriberRepository.save(subscriber("c1", "alice")))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
