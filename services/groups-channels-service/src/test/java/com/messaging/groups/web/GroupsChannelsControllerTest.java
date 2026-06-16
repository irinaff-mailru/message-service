package com.messaging.groups.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import com.messaging.common.web.GlobalExceptionHandler;
import com.messaging.common.web.ResourceNotFoundException;
import com.messaging.groups.api.model.Channel;
import com.messaging.groups.api.model.ChannelSubscription;
import com.messaging.groups.api.model.Group;
import com.messaging.groups.service.ChannelService;
import com.messaging.groups.service.GroupService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(GroupsChannelsController.class)
@Import(GlobalExceptionHandler.class)
class GroupsChannelsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GroupService groupService;
    @MockBean
    private ChannelService channelService;

    @Test
    void createGroupReturnsCreated() throws Exception {
        when(groupService.createGroup(any())).thenReturn(new Group()
                .groupId("g1").name("team").ownerId("alice")
                .timestamp(OffsetDateTime.now(ZoneOffset.UTC)).participantIds(List.of("alice", "bob")));

        mockMvc.perform(post("/api/groups")
                        .contentType("application/json")
                        .content("{\"name\":\"team\",\"ownerId\":\"alice\",\"participantIds\":[\"bob\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.groupId").value("g1"))
                .andExpect(jsonPath("$.participantIds[0]").value("alice"));
    }

    @Test
    void createGroupWithEmptyParticipantsReturnsValidationError() throws Exception {
        mockMvc.perform(post("/api/groups")
                        .contentType("application/json")
                        .content("{\"name\":\"team\",\"ownerId\":\"alice\",\"participantIds\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void getGroupUsersReturnsNotFoundForMissingGroup() throws Exception {
        when(groupService.getGroupUsers("missing"))
                .thenThrow(new ResourceNotFoundException("Group not found: missing"));

        mockMvc.perform(get("/api/groups/missing/users"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void createChannelReturnsCreated() throws Exception {
        when(channelService.createChannel(any())).thenReturn(new Channel()
                .channelId("c1").name("news").ownerId("alice").channelUrl("news-abc")
                .timestamp(OffsetDateTime.now(ZoneOffset.UTC)));

        mockMvc.perform(post("/api/channels")
                        .contentType("application/json")
                        .content("{\"name\":\"news\",\"ownerId\":\"alice\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.channelUrl").value("news-abc"));
    }

    @Test
    void joinChannelReturnsSubscription() throws Exception {
        when(channelService.joinChannel(eq("c1"), eq("bob")))
                .thenReturn(new ChannelSubscription().channelId("c1").userId("bob"));

        mockMvc.perform(post("/api/channels/c1/subscribers")
                        .contentType("application/json")
                        .content("{\"userId\":\"bob\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("bob"));
    }
}
