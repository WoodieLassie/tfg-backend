package es.judith.controller.impl;

import es.judith.bo.AuthBO;
import es.judith.bo.ChatMessageBO;
import es.judith.bo.UserBO;
import es.judith.controller.ChatController;
import es.judith.domain.chat.ChatMessage;
import es.judith.domain.chat.ChatNotification;
import es.judith.domain.user.User;
import es.judith.dto.chat.ChatMessageDTO;
import es.judith.dto.chat.ChatMessageInputDTO;
import es.judith.exceptions.BadInputException;
import es.judith.exceptions.ForbiddenException;
import es.judith.exceptions.NotExistingIdException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.io.Serial;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/messages")
@Tag(name = "chats")
//TODO: Autenticacion. currentUser, etc
public class ChatControllerImpl implements ChatController {

    @Serial
    private static final long serialVersionUID = -5184484261232203919L;
    private static final Logger LOG = LoggerFactory.getLogger(ChatControllerImpl.class);
    private final transient UserBO userBO;
    private final transient ChatMessageBO chatMessageBO;
    private final transient AuthBO authBO;
    private final transient SimpMessagingTemplate messagingTemplate;

    public ChatControllerImpl(UserBO userBO, ChatMessageBO chatMessageBO, AuthBO authBO, SimpMessagingTemplate messagingTemplate) {
        this.userBO = userBO;
        this.chatMessageBO = chatMessageBO;
        this.authBO = authBO;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    @Operation(
            method = "GET",
            summary = "Get all messages between two users")
    @ApiResponse(
            responseCode = "200",
            description = "OK",
            content = {
                    @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = ChatMessageDTO.class)))
            })
    @ApiResponse(
            responseCode = "403",
            description = "Forbidden",
            content = @Content(schema = @Schema(hidden = true)))
    @SecurityRequirement(name = "Authorization")
    @GetMapping("/{senderId}/{receiverId}")
    public ResponseEntity<Page<ChatMessageDTO>> getMessages(
            @PathVariable Long senderId,
            @PathVariable Long receiverId,
            @Parameter @RequestParam(defaultValue = "0") Integer page,
            @Parameter @RequestParam(defaultValue = "20") Integer size,
            @PageableDefault(size = 20) Pageable pageable) {
        LOG.debug("ChatControllerImpl: Fetching all messages");
        List<ChatMessage> chatMessages = chatMessageBO.findChatMessages(senderId, receiverId);
        List<ChatMessageDTO> convertedChatMessages = new ArrayList<>();
        for (ChatMessage chatMessage : chatMessages) {
            convertedChatMessages.add(chatMessageBO.convertToDTO(chatMessage));
        }
        int start = (int)pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), convertedChatMessages.size());
        Page<ChatMessageDTO> pagedConvertedChatMessages = new PageImpl<>(convertedChatMessages.subList(start, end), pageable, convertedChatMessages.size());
        return ResponseEntity.ok(pagedConvertedChatMessages);
    }

    @Override
    @SecurityRequirement(name = "Authorization")
    @MessageMapping("/chat")
    public void processMessage(@Payload ChatMessageInputDTO chatMessageDTO, Principal principal) {
        if (principal == null) {
            throw new ForbiddenException("Sesión STOMP sin usuario autenticado");
        }
        String username = principal.getName();
        if (!chatMessageDTO.allFieldsArePresent()) {
            throw new BadInputException("All fields must be present in request body");
        }
        if (chatMessageBO.checkForIllegalStrings(chatMessageDTO.getContent(), 255)) {
            throw new BadInputException("Message content cannot be greater than 255 characters");
        }
        User userSender = userBO.findByEmail(username);
        User userReceiver = userBO.findOne(chatMessageDTO.getUserReceiverId());
        if (userSender == null || userReceiver == null) {
            throw new NotExistingIdException(
                    "Invalid user IDs"
            );
        }
        ChatMessage chatMessageToSave = chatMessageDTO.obtainDomainObject();
        chatMessageToSave.setReceiverUser(userReceiver);
        chatMessageToSave.setSenderUser(userSender);
        //TODO: Solo posible si el usuario es una amistad. Inyectar friendBO
        LOG.debug("ChatControllerImpl: Processing new message");
        chatMessageBO.saveMessage(chatMessageToSave);
        messagingTemplate.convertAndSendToUser(
                chatMessageToSave.getReceiverUser().getUsername(),
                "/queue/messages",
                ChatNotification.builder()
                        .chatRoomReference(chatMessageToSave.getChatRoom().getChatRoomReference())
                        .userSenderName(chatMessageToSave.getSenderUser().getUsername())
                        .userReceiverName(chatMessageToSave.getReceiverUser().getUsername())
                        .content(chatMessageToSave.getContent())
                        .build()
        );
    }
}
