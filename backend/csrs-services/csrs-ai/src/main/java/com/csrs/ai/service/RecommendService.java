package com.csrs.ai.service;
import com.csrs.ai.dto.BehaviorLogDTO;
import com.csrs.ai.dto.RecommendRequestDTO;
import com.csrs.ai.dto.RecommendResultDTO;
import java.util.List;

public interface RecommendService {
    List<RecommendResultDTO> recommend(RecommendRequestDTO req);
    void logBehavior(BehaviorLogDTO dto);
    void buildUserProfile(Long userId);
}