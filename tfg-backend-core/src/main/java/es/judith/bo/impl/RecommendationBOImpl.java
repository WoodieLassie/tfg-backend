package es.judith.bo.impl;

import es.judith.bo.RecommendationBO;
import es.judith.bo.ShowBO;
import es.judith.bo.UserBO;
import es.judith.dao.RecommendationRepository;
import es.judith.domain.Recommendation;
import es.judith.domain.Show;
import es.judith.domain.user.User;
import es.judith.dto.show.ShowNoSeasonsDTO;
import es.judith.dto.user.UserProfileDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serial;
import java.util.*;

@Service
@Transactional
public class RecommendationBOImpl extends GenericBOImpl<Recommendation, Long, RecommendationRepository> implements RecommendationBO {

    private final transient UserBO userBO;
    private final transient ShowBO showBO;
    @Serial
    private static final long serialVersionUID = -1398957659191482019L;
    private static final Logger LOG = LoggerFactory.getLogger(RecommendationBOImpl.class);

    public RecommendationBOImpl(RecommendationRepository repository, UserBO userBO, ShowBO showBO) {
        super(repository);
        this.userBO = userBO;
        this.showBO = showBO;
    }

    @Override
    @Transactional(readOnly = true)
    public ArrayList<Map<String, String>> getAllSentRecommendations(Long userId) {
        LOG.debug("RecommendationBOImpl: getAllSentRecomendations");
        List<Recommendation> sentRecommendations = this.repository.getAllSentRecommendations(userId);
        Map<Long, Long> recommendationSentToIds = new HashMap<>();
        for (Recommendation sentRecommendation : sentRecommendations) {
            recommendationSentToIds.put(sentRecommendation.getShow().getId(), sentRecommendation.getUserReceiver().getId());
        }
        return convertToDTO(recommendationSentToIds);
    }

    @Override
    @Transactional(readOnly = true)
    public ArrayList<Map<String, String>> getAllSentRecommendationsByShowId(Long userId, Long showId) {
        LOG.debug("RecommendationBOImpl: getAllSentRecomendationsByShowId");
        List<Recommendation> sentRecommendations = this.repository.getAllSentRecommendationsByShowId(userId, showId);
        Map<Long, Long> recommendationSentToIds = new HashMap<>();
        for (Recommendation sentRecommendation : sentRecommendations) {
            recommendationSentToIds.put(sentRecommendation.getShow().getId(), sentRecommendation.getUserReceiver().getId());
        }
        return convertToDTO(recommendationSentToIds);
    }

    @Override
    @Transactional(readOnly = true)
    public ArrayList<Map<String, String>> getAllReceivedRecommendations(Long userId) {
        LOG.debug("RecommendationBOImpl: getAllReceivedRecomendations");
        List<Recommendation> receivedRecommendations = this.repository.getAllReceivedRecommendations(userId);
        Map<Long, Long> recommendationReceivedFromIds = new HashMap<>();
        for (Recommendation receivedRecommendation : receivedRecommendations) {
            recommendationReceivedFromIds.put(receivedRecommendation.getShow().getId(), receivedRecommendation.getUserSender().getId());
        }
        return convertToDTO(recommendationReceivedFromIds);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean checkIfRecommended(Long senderId, Long receiverId, Long showId) {
        LOG.debug("RecommendationBOImpl: checkIfRecommended");
        return this.repository.getBySenderAndReceiverAndShowId(senderId, receiverId, showId) != null;
    }

    @Override
    public ArrayList<Map<String, String>> convertToDTO(Map<Long, Long> recommendations) {
        LOG.debug("RecommendationBOImpl: convertToDTO");
        ArrayList<Map<String, String>> allRecommendationInfo = new ArrayList<>();
        for(Map.Entry<Long, Long> recommendation : recommendations.entrySet()){
            UserProfileDTO userDTO = new UserProfileDTO();
            ShowNoSeasonsDTO showDTO = new ShowNoSeasonsDTO();
            Map<String, String> userAndShowInformation = new HashMap<>();
            User user = userBO.findOne(recommendation.getValue());
            Show show = showBO.findOne(recommendation.getKey());
            userDTO.loadFromDomain(user);
            showDTO.loadFromDomain(show);
            userAndShowInformation.put("userId", String.valueOf(userDTO.getId()));
            userAndShowInformation.put("userName", userDTO.getUsername());
            userAndShowInformation.put("showId", String.valueOf(showDTO.getId()));
            userAndShowInformation.put("showName", showDTO.getName());
            userAndShowInformation.put("showImageUrl", showDTO.getImageUrl());
            userAndShowInformation.put("userImageUrl", userDTO.getImageUrl());
            allRecommendationInfo.add(userAndShowInformation);
        }
        return allRecommendationInfo;
    }
}
