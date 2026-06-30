package com.messaging.groups.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import com.messaging.groups.domain.ChannelDocument;
import com.messaging.groups.domain.ChannelSubscriberDocument;
import com.messaging.groups.domain.GroupDocument;
import com.messaging.groups.domain.GroupParticipantDocument;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Тот же контракт хранилища, что и {@link GroupsChannelsRepositoryIT}, но на профиле
 * postgres — проверяем взаимозаменяемость реализаций портов. Дубликат связи нарушает
 * unique-constraint → {@link DataIntegrityViolationException} (аналог DuplicateKeyException в Mongo).
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("postgres")
class GroupsChannelsJpaIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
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

    private GroupDocument group(String id, String name) {
        GroupDocument g = new GroupDocument();
        g.setId(id);
        g.setName(name);
        g.setOwnerId("alice");
        g.setTimestamp(Instant.now());
        return g;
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
    void persistsAndReadsGroup() {
        GroupDocument saved = groupRepository.save(group("g1", "team"));

        assertThat(saved.getId()).isEqualTo("g1");
        assertThat(groupRepository.findById("g1")).get()
                .extracting(GroupDocument::getName).isEqualTo("team");
        assertThat(groupRepository.existsById("g1")).isTrue();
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
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findsChannelSubscribersAndUserChannels() {
        ChannelDocument channel = new ChannelDocument();
        channel.setId("c1");
        channel.setName("news");
        channel.setOwnerId("alice");
        channel.setChannelUrl("news-abc");
        channel.setTimestamp(Instant.now());
        ChannelDocument savedChannel = channelRepository.save(channel);
        assertThat(savedChannel.getId()).isEqualTo("c1");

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
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
