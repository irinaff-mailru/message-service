package com.messaging.groups.service;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.messaging.common.web.ResourceNotFoundException;
import com.messaging.groups.api.model.CreateGroupRequest;
import com.messaging.groups.api.model.Group;
import com.messaging.groups.domain.GroupDocument;
import com.messaging.groups.domain.GroupParticipantDocument;
import com.messaging.groups.mapper.GroupMapper;
import com.messaging.groups.repository.GroupParticipantRepository;
import com.messaging.groups.repository.GroupRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupParticipantRepository participantRepository;
    private final GroupMapper mapper;

    /** Создаёт группу и фиксирует её состав (владелец входит в группу автоматически). */
    public Group createGroup(CreateGroupRequest request) {
        GroupDocument group = new GroupDocument();
        group.setId(UUID.randomUUID().toString());
        group.setName(request.getName());
        group.setOwnerId(request.getOwnerId());
        group.setTimestamp(Instant.now());
        GroupDocument saved = groupRepository.save(group);

        Set<String> members = new LinkedHashSet<>();
        members.add(request.getOwnerId());
        members.addAll(request.getParticipantIds());
        members.forEach(userId -> addParticipant(saved.getId(), userId));

        return mapper.toDto(saved, List.copyOf(members));
    }

    /** Идентификаторы участников группы. */
    public List<String> getGroupUsers(String groupId) {
        requireGroup(groupId);
        return participantRepository.findByGroupId(groupId).stream()
                .map(GroupParticipantDocument::getUserId)
                .toList();
    }

    /** Группы пользователя (для домашней страницы) вместе с их составом. */
    public List<Group> getUserGroups(String userId) {
        return participantRepository.findByUserId(userId).stream()
                .map(GroupParticipantDocument::getGroupId)
                .distinct()
                .map(groupRepository::findById)
                .flatMap(java.util.Optional::stream)
                .map(group -> mapper.toDto(group, participantIdsOf(group.getId())))
                .toList();
    }

    private List<String> participantIdsOf(String groupId) {
        return participantRepository.findByGroupId(groupId).stream()
                .map(GroupParticipantDocument::getUserId)
                .toList();
    }

    private void addParticipant(String groupId, String userId) {
        if (participantRepository.existsByGroupIdAndUserId(groupId, userId)) {
            return;
        }
        GroupParticipantDocument participant = new GroupParticipantDocument();
        participant.setGroupId(groupId);
        participant.setUserId(userId);
        participantRepository.save(participant);
    }

    private void requireGroup(String groupId) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResourceNotFoundException("Group not found: " + groupId);
        }
    }
}
