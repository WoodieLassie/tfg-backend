package es.judith.bo;

import es.judith.domain.Recommendation;

import java.util.*;

public interface RecommendationBO extends GenericBO<Recommendation, Long> {
    ArrayList<Map<String, String>> getAllSentRecommendations(Long userId);
    ArrayList<Map<String, String>> getAllSentRecommendationsByShowId(Long userId, Long showId);
    ArrayList<Map<String, String>> getAllReceivedRecommendations(Long userId);
    boolean checkIfRecommended(Long senderId, Long receiverId, Long showId);
    ArrayList<Map<String, String>> convertToDTO(Map<Long, ArrayList<Long>> recommendations);
}
