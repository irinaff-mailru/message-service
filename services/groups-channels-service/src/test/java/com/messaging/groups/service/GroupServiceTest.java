package com.messaging.groups.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import com.messaging.common.web.ResourceNotFoundException;
import com.messaging.groups.api.model.CreateGroupRequest;
import com.messaging.groups.api.model.Group;
import com.messaging.groups.domain.GroupDocument;
import com.messaging.groups.domain.GroupParticipantDocument;
import com.messaging.groups.mapper.GroupMapperImpl;
import com.messaging.groups.repository.GroupParticipantRepository;
import com.messaging.groups.repository.GroupRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    @Mock
    private GroupRepository groupRepository;
    @Mock
    private GroupParticipantRepository participantRepository;
    @Spy
    private GroupMapperImpl mapper;

    @InjectMocks
    private GroupService service;

    @Test
    void createGroupSavesGroupAndDeduplicatedMembersIncludingOwner() {
        when(groupRepository.save(any(GroupDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(participantRepository.existsByGroupIdAndUserId(anyString(), anyString())).thenReturn(false);

        CreateGroupRequest request = new CreateGroupRequest()
                .name("team").ownerId("alice").participantIds(List.of("bob", "alice", "carol"));

        Group group = service.createGroup(request);

        assertThat(group.getGroupId()).isNotBlank();
        assertThat(group.getName()).isEqualTo("team");
        // owner + bob + carol (alice не дублируется)
        assertThat(group.getParticipantIds()).containsExactlyInAnyOrder("alice", "bob", "carol");
        verify(participantRepository, times(3)).save(any(GroupParticipantDocument.class));
    }

    @Test
    void createGroupSkipsExistingParticipant() {
        when(groupRepository.save(any(GroupDocument.class))).thenAnswer(inv -> inv.getArgument(0));
        when(participantRepository.existsByGroupIdAndUserId(anyString(), eq("alice"))).thenReturn(true);
        when(participantRepository.existsByGroupIdAndUserId(anyString(), eq("bob"))).thenReturn(false);

        service.createGroup(new CreateGroupRequest().name("t").ownerId("alice").participantIds(List.of("bob")));

        // alice уже есть → не сохраняем повторно, только bob
        verify(participantRepository, times(1)).save(any(GroupParticipantDocument.class));
    }

    @Test
    void getGroupUsersReturnsMembers() {
        when(groupRepository.existsById("g1")).thenReturn(true);
        when(participantRepository.findByGroupId("g1")).thenReturn(List.of(
                participant("g1", "alice"), participant("g1", "bob")));

        assertThat(service.getGroupUsers("g1")).containsExactly("alice", "bob");
    }

    @Test
    void getGroupUsersThrowsWhenGroupMissing() {
        when(groupRepository.existsById("missing")).thenReturn(false);

        assertThatThrownBy(() -> service.getGroupUsers("missing"))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(participantRepository, never()).findByGroupId(anyString());
    }

    private GroupParticipantDocument participant(String groupId, String userId) {
        GroupParticipantDocument p = new GroupParticipantDocument();
        p.setGroupId(groupId);
        p.setUserId(userId);
        return p;
    }
}
