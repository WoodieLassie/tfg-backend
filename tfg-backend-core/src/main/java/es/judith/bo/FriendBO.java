package es.judith.bo;

import es.judith.domain.Friend;
import es.judith.dto.user.UserProfileDTO;

import java.util.ArrayList;
import java.util.Map;

public interface FriendBO extends GenericBO<Friend, Long> {
    ArrayList<Map<String, String>> getAllFriends(Long userId);
    ArrayList<Map<String, String>> getAllSentRequests(Long userId);
    ArrayList<Map<String, String>> getAllReceivedRequests(Long userId);
    boolean checkIfRelated(Long userId, Long friendId);
    boolean checkIfFriend(Long userId, Long friendId);
    boolean checkIfRequestReceiver(Long userId, Long friendId);
    Friend findByUserIds(Long userId, Long friendId);
    ArrayList<Map<String, String>> convertToDTO(Map<Long, Long> friendRequests);
}
