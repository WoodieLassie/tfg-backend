package es.judith.controller.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.judith.bo.*;
import es.judith.config.JwtFilter;
import es.judith.config.SecurityConfig;
import es.judith.domain.user.User;
import es.judith.security.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@ContextConfiguration(classes = ChatControllerImpl.class)
@WebMvcTest(ChatControllerImpl.class)
@Import({
        SecurityConfig.class,
        JwtFilter.class,
        ChatControllerImplTest.SecurityBeans.class
})
public class ChatControllerImplTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtBO jwtBO;
    @MockitoBean
    private CustomUserDetailsService userDetailsService;
    @MockitoBean
    private ChatMessageBO chatMessageBO;
    @MockitoBean
    private UserBO userBO;
    @MockitoBean
    private SimpMessagingTemplate messagingTemplate;
    @MockitoBean
    private FriendBO friendBO;
    @MockitoBean
    private AuthBO authBO;

    @TestConfiguration
    static class SecurityBeans {
        @Bean
        BCryptPasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder(10);
        }
    }

    @Test
    @WithMockUser(authorities = "USER")
    void getMessagesOk() throws Exception {
        User user1 = new User();
        user1.setId(1L);
        User user2 = new User();
        user2.setId(2L);
        given(authBO.getCurrentUser()).willReturn(user1);
        given(friendBO.checkIfFriend(user1.getId(), user2.getId())).willReturn(true);
        given(chatMessageBO.findChatMessages(1L, 2L)).willReturn(List.of());
        mockMvc.perform(get("/api/messages/{senderId}/{receiverId}", 1L, 2L))
                .andExpect(status().isOk())
                .andDo(print());
    }
    @Test
    @WithAnonymousUser
    void getMessagesForbiddenNotLoggedIn() throws Exception {
        User user = new User();
        user.setId(1L);
        User user2 = new User();
        user2.setId(2L);
        given(authBO.getCurrentUser()).willReturn(user);
        given(friendBO.checkIfFriend(user.getId(), user2.getId())).willReturn(true);
        given(chatMessageBO.findChatMessages(1L, 2L)).willReturn(List.of());
        mockMvc.perform(get("/api/messages/{senderId}/{receiverId}", 1L, 2L))
                .andExpect(status().isForbidden())
                .andDo(print());
    }
    @Test
    @WithMockUser(authorities = "USER")
    void getMessagesForbiddenUserIsNotFriend() throws Exception {
        User user1 = new User();
        user1.setId(1L);
        User user2 = new User();
        user2.setId(2L);
        given(authBO.getCurrentUser()).willReturn(user1);
        given(friendBO.checkIfFriend(user1.getId(), user2.getId())).willReturn(false);
        given(chatMessageBO.findChatMessages(1L, 2L)).willReturn(List.of());
        mockMvc.perform(get("/api/messages/{senderId}/{receiverId}", 1L, 2L))
                .andExpect(status().isForbidden())
                .andDo(print());
    }
    @Test
    @WithMockUser(authorities = "USER")
    void getMessagesForbiddenUserIsNotInSelectedConversation() throws Exception {
        User user1 = new User();
        user1.setId(1L);
        User user2 = new User();
        user2.setId(2L);
        given(authBO.getCurrentUser()).willReturn(user1);
        given(friendBO.checkIfFriend(user1.getId(), user2.getId())).willReturn(true);
        given(chatMessageBO.findChatMessages(1L, 2L)).willReturn(List.of());
        mockMvc.perform(get("/api/messages/{senderId}/{receiverId}", 3L, 2L))
                .andExpect(status().isForbidden())
                .andDo(print());
    }
}
