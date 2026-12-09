package es.judith.controller.impl;

import es.judith.bo.AuthBO;
import es.judith.bo.FriendBO;
import es.judith.bo.UserBO;
import es.judith.controller.FriendController;
import es.judith.domain.Friend;
import es.judith.domain.user.User;
import es.judith.dto.friend.FriendDTO;
import es.judith.dto.friend.FriendInputDTO;
import es.judith.dto.swagger.FriendSwaggerDTO;
import es.judith.dto.user.UserProfileDTO;
import es.judith.exceptions.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.Serial;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/friends")
@Tag(name = "friends")
public class FriendControllerImpl implements FriendController {

    @Serial
    private static final long serialVersionUID = 4464637391250250507L;
    private final transient FriendBO friendBO;
    private final transient AuthBO authBO;
    private static final Logger LOG = LoggerFactory.getLogger(FriendControllerImpl.class);
    private final transient UserBO userBO;

    public FriendControllerImpl(FriendBO friendBO, AuthBO authBO, UserBO userBO) {
        this.friendBO = friendBO;
        this.authBO = authBO;
        this.userBO = userBO;
    }

    @Override
    @Operation(
            method = "GET",
            summary = "Get all friendships")
    @ApiResponse(
            responseCode = "200",
            description = "OK",
            content = {
                    @Content(mediaType = "application/json", schema = @Schema(implementation = FriendSwaggerDTO.class))
            })
    @ApiResponse(
            responseCode = "403",
            description = "Forbidden",
            content = @Content(schema = @Schema(hidden = true)))
    @SecurityRequirement(name = "Authorization")
    @GetMapping
    public ResponseEntity<Page<Map.Entry<Long, UserProfileDTO>>> findAllFriends(@Parameter @RequestParam(defaultValue = "0") Integer page,
                                                                                @Parameter @RequestParam(defaultValue = "20") Integer size,
                                                                                @PageableDefault(size = 20) Pageable pageable) {
        LOG.debug("FriendControllerImpl: Finding all friendships");
        Long currentUserId = authBO.getCurrentUser().getId();
        Map<Long, UserProfileDTO> currentUserFriends = friendBO.getAllFriends(currentUserId);
        int start = (int)pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), currentUserFriends.size());
        ArrayList<Map.Entry<Long, UserProfileDTO>> currentUserFriendsToList = new ArrayList<>(currentUserFriends.entrySet());
        Page<Map.Entry<Long, UserProfileDTO>> pagedCurrentUserFriends = new PageImpl<>(currentUserFriendsToList.subList(start, end), pageable, currentUserFriendsToList.size());
        return ResponseEntity.status(HttpStatus.OK).body(pagedCurrentUserFriends);
    }

    @Override
    @Operation(
            method = "GET",
            summary = "Get all sent unaccepted friend requests")
    @ApiResponse(
            responseCode = "200",
            description = "OK",
            content = {
                    @Content(mediaType = "application/json", schema = @Schema(implementation = FriendSwaggerDTO.class))
            })
    @ApiResponse(
            responseCode = "401",
            description = "Unauthorized",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "403",
            description = "Forbidden",
            content = @Content(schema = @Schema(hidden = true)))
    @SecurityRequirement(name = "Authorization")
    @GetMapping("/requests")
    public ResponseEntity<Page<Map.Entry<Long, UserProfileDTO>>> findAllSentRequests(@Parameter @RequestParam(defaultValue = "0") Integer page,
                                                                         @Parameter @RequestParam(defaultValue = "20") Integer size,
                                                                         @PageableDefault(size = 20) Pageable pageable) {
        LOG.debug("FriendControllerImpl: Finding all sent requests");
        Long currentUserId = authBO.getCurrentUser().getId();
        Map<Long, UserProfileDTO> currentSentRequests = friendBO.getAllSentRequests(currentUserId);
        int start = (int)pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), currentSentRequests.size());
        ArrayList<Map.Entry<Long, UserProfileDTO>> currentSentRequestsToList = new ArrayList<>(currentSentRequests.entrySet());
        Page<Map.Entry<Long, UserProfileDTO>> pagedCurrentSentRequests = new PageImpl<>(currentSentRequestsToList.subList(start, end), pageable, currentSentRequestsToList.size());
        return ResponseEntity.status(HttpStatus.OK).body(pagedCurrentSentRequests);
    }

    @Override
    @Operation(
            method = "GET",
            summary = "Get all unaccepted received requests")
    @ApiResponse(
            responseCode = "200",
            description = "OK",
            content = {
                    @Content(mediaType = "application/json", schema = @Schema(implementation = FriendSwaggerDTO.class))
            })
    @ApiResponse(
            responseCode = "401",
            description = "Unauthorized",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "403",
            description = "Forbidden",
            content = @Content(schema = @Schema(hidden = true)))
    @SecurityRequirement(name = "Authorization")
    @GetMapping("/requested")
    public ResponseEntity<Page<Map.Entry<Long, UserProfileDTO>>> findAllReceivedRequests(@Parameter @RequestParam(defaultValue = "0") Integer page,
                                                                                         @Parameter @RequestParam(defaultValue = "20") Integer size,
                                                                                         @PageableDefault(size = 20) Pageable pageable) {
        LOG.debug("FriendControllerImpl: Finding all received requests");
        Long currentUserId = authBO.getCurrentUser().getId();
        Map<Long, UserProfileDTO> currentReceivedRequests = friendBO.getAllReceivedRequests(currentUserId);
        int start = (int)pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), currentReceivedRequests.size());
        ArrayList<Map.Entry<Long, UserProfileDTO>> currentReceivedRequestsToList = new ArrayList<>(currentReceivedRequests.entrySet());
        Page<Map.Entry<Long, UserProfileDTO>> pagedCurrentReceivedRequests = new PageImpl<>(currentReceivedRequestsToList.subList(start, end), pageable, currentReceivedRequestsToList.size());
        return ResponseEntity.status(HttpStatus.OK).body(pagedCurrentReceivedRequests);
    }

    @Override
    @Operation(
            method = "GET",
            summary = "Get friendship status between two users")
    @ApiResponse(
            responseCode = "200",
            description = "OK",
            content = {
                    @Content(mediaType = "application/json", schema = @Schema(implementation = FriendSwaggerDTO.class))
            })
    @ApiResponse(
            responseCode = "401",
            description = "Unauthorized",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "403",
            description = "Forbidden",
            content = @Content(schema = @Schema(hidden = true)))
    @SecurityRequirement(name = "Authorization")
    @GetMapping("/status/{otherUserId}")
    public ResponseEntity<HashMap<String, String>> checkStatus(@PathVariable Long otherUserId) {
        User currentUser = authBO.getCurrentUser();
        Friend friendship;
        LOG.debug("FriendControllerImpl: Checking status between user with id {} and user with id {}", currentUser.getId(), otherUserId);
        HashMap<String, String> response = new HashMap<>();
        if (!userBO.exists(otherUserId)) {
            throw new NotFoundException("User with id " + otherUserId + " does not exist");
        }
        if (!friendBO.checkIfRelated(currentUser.getId(), otherUserId)) {
            response.put("friendshipStatus", "none");
            response.put("friendshipId", null);
            return ResponseEntity.ok(response);
        }
        else if (friendBO.checkIfFriend(currentUser.getId(), otherUserId)) {
            friendship = friendBO.findByUserIds(currentUser.getId(), otherUserId);
            response.put("friendshipStatus", "friend");
            response.put("friendshipId", String.valueOf(friendship.getId()));
        }
        else if (friendBO.checkIfRequestReceiver(currentUser.getId(), otherUserId)) {
            friendship = friendBO.findByUserIds(otherUserId, currentUser.getId());
            response.put("friendshipStatus", "receiver");
            response.put("friendshipId", String.valueOf(friendship.getId()));
        }
        else {
            friendship = friendBO.findByUserIds(currentUser.getId(), otherUserId);
            response.put("friendshipStatus", "sender");
            response.put("friendshipId", String.valueOf(friendship.getId()));
        }
        return ResponseEntity.ok(response);
    }

    @Override
    @Operation(method = "POST", summary = "Send a friend request")
    @ApiResponse(
            responseCode = "204",
            description = "No Content",
            content = {@Content(schema = @Schema(implementation = Friend.class))})
    @ApiResponse(
            responseCode = "403",
            description = "Forbidden",
            content = @Content(schema = @Schema(hidden = true)))
    @ApiResponse(
            responseCode = "401",
            description = "Unauthorized",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "409",
            description = "Conflict",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "400",
            description = "Bad Request",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "404",
            description = "Not Found",
            content = {@Content(schema = @Schema(hidden = true))})
    @SecurityRequirement(name = "Authorization")
    @PostMapping
    public ResponseEntity<Friend> sendRequest(@RequestBody FriendInputDTO friendInputDTO) {
        if (!friendInputDTO.allFieldsArePresent()) {
            throw new BadInputException("All fields must be present in request body");
        }
        User currentUser = authBO.getCurrentUser();
        if (Objects.equals(currentUser.getId(), friendInputDTO.getUserReceiverId())) {
            throw new BadInputException(
                    "You cannot be your own friend, sorry :("
            );
        }
        User requestedUser = userBO.findOne(friendInputDTO.getUserReceiverId());
        if (requestedUser == null) {
            throw new NotExistingIdException(
                    "User with id " + friendInputDTO.getUserReceiverId() + " does not exist"
            );
        }
        if (friendBO.checkIfRelated(currentUser.getId(), friendInputDTO.getUserReceiverId())) {
            throw new AlreadyExistsException(
                    "An active request or a friendship with this user already exists"
            );
        }
        Friend friend = friendInputDTO.obtainDomainObject();
        friend.setUserReceiver(requestedUser);
        friend.setUserSender(currentUser);
        LOG.debug("FriendControllerImpl: Sending friend request");
        friendBO.save(friend);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(null);
    }

    @Override
    @Operation(method = "PATCH", summary = "Accept a friend request")
    @ApiResponse(
            responseCode = "204",
            description = "No Content",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "403",
            description = "Forbidden",
            content = @Content(schema = @Schema(hidden = true)))
    @ApiResponse(
            responseCode = "401",
            description = "Unauthorized",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "409",
            description = "Conflict",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "400",
            description = "Bad Request",
            content = {@Content(schema = @Schema(hidden = true))})
    @SecurityRequirement(name = "Authorization")
    @PatchMapping("/requested/{requestId}")
    public ResponseEntity<FriendDTO> acceptRequest(@PathVariable Long requestId) {
        User currentUser = authBO.getCurrentUser();
        Friend friendRequest = friendBO.findOne(requestId);
        if (friendRequest == null) {
            throw new NotExistingIdException(
                    "Friend request with id " + requestId + " doest no exist"
            );
        }
        if (!friendBO.checkIfRequestReceiver(currentUser.getId(), friendRequest.getUserSender().getId())) {
            throw new ForbiddenException("Operation not allowed");
        }
        if (friendRequest.isRequestStatus()) {
            throw new AlreadyExistsException(
                    "Friend request has already been accepted"
            );
        }
        friendRequest.setRequestStatus(true);
        friendRequest.setId(requestId);
        LOG.debug("FriendControllerImpl: Accepting request with id {}", requestId);
        friendBO.save(friendRequest);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(null);
    }

    @Override
    @Operation(
            method = "DELETE",
            summary = "Delete a friend or an unaccepted friend request")
    @ApiResponse(
            responseCode = "204",
            description = "No content",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "403",
            description = "Forbidden",
            content = @Content(schema = @Schema(hidden = true)))
    @ApiResponse(
            responseCode = "401",
            description = "Unauthorized",
            content = {@Content(schema = @Schema(hidden = true))})
    @ApiResponse(
            responseCode = "404",
            description = "Not Found",
            content = @Content(schema = @Schema(hidden = true)))
    @SecurityRequirement(name = "Authorization")
    @DeleteMapping("/{requestId}")
    public ResponseEntity<FriendDTO> delete(@PathVariable Long requestId) {
        User currentUser = authBO.getCurrentUser();
        Friend friendRequest = friendBO.findOne(requestId);
        if (friendRequest == null) {
            throw new NotExistingIdException(
                    "Friend request with id " + requestId + " doest no exist"
            );
        }
        if (Objects.equals(currentUser.getId(), friendRequest.getUserSender().getId())) {
            if (!friendBO.checkIfRelated(currentUser.getId(), friendRequest.getUserReceiver().getId())) {
                throw new ForbiddenException("Operation not allowed");
            }
        }
        else if (!friendBO.checkIfRelated(currentUser.getId(), friendRequest.getUserSender().getId())) {
            throw new ForbiddenException("Operation not allowed");
        }
        LOG.debug("FriendControllerImpl: Deleting friendship with id {}", requestId);
        friendBO.delete(requestId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(null);
    }
}
