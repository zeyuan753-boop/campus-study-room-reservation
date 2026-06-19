package com.csrs.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csrs.ai.domain.RecommendLog;
import com.csrs.ai.domain.UserBehavior;
import com.csrs.ai.domain.UserProfile;
import com.csrs.ai.dto.BehaviorLogDTO;
import com.csrs.ai.dto.RecommendRequestDTO;
import com.csrs.ai.dto.RecommendResultDTO;
import com.csrs.ai.repository.RecommendLogMapper;
import com.csrs.ai.repository.UserBehaviorMapper;
import com.csrs.ai.repository.UserProfileMapper;
import com.csrs.ai.service.RecommendService;
import com.csrs.room.domain.StudyRoom;
import com.csrs.room.repository.StudyRoomMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI推荐服务实现
 * <p>支持冷启动推荐和协同过滤推荐两种策略</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendServiceImpl implements RecommendService {

    private final StudyRoomMapper roomMapper;
    private final UserBehaviorMapper behaviorMapper;
    private final UserProfileMapper profileMapper;
    private final RecommendLogMapper recommendLogMapper;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public List<RecommendResultDTO> recommend(RecommendRequestDTO req) {
        long startMs = System.currentTimeMillis();
        UserProfile profile = profileMapper.selectOne(
            new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, req.getUserId()));
        boolean isColdStart = profile == null || profile.getIsColdStart() == 1;

        List<StudyRoom> allRooms = roomMapper.selectList(
            new LambdaQueryWrapper<StudyRoom>().eq(StudyRoom::getStatus, 1));
        String strategy = isColdStart ? "COLD_START" : "COLLABORATIVE";
        List<RecommendResultDTO> results = isColdStart
            ? coldStartRecommend(allRooms, req)
            : collaborativeRecommend(allRooms, profile, req);

        int responseMs = (int) (System.currentTimeMillis() - startMs);
        try {
            RecommendLog log = RecommendLog.builder()
                .userId(req.getUserId()).strategy(strategy)
                .requestContext(objectMapper.writeValueAsString(req))
                .results(objectMapper.writeValueAsString(results.stream().limit(5).collect(Collectors.toList())))
                .conversion(0).responseTimeMs(responseMs).build();
            recommendLogMapper.insert(log);
        } catch (Exception e) {
            log.warn("推荐日志记录失败", e);
        }
        return results.stream().limit(5).collect(Collectors.toList());
    }

    /**
     * 冷启动推荐：基于自习室热门度和可用座位数
     */
    private List<RecommendResultDTO> coldStartRecommend(List<StudyRoom> rooms, RecommendRequestDTO req) {
        return rooms.stream()
            .sorted((a, b) -> Integer.compare(b.getAvailableSeats(), a.getAvailableSeats()))
            .limit(10)
            .map(r -> {
                double score = 0.5 + 0.5 * r.getAvailableSeats() / Math.max(r.getTotalSeats(), 1);
                return toResultDTO(r, BigDecimal.valueOf(score),
                    List.of("热门自习室", "空闲座位多"));
            })
            .collect(Collectors.toList());
    }

    /**
     * 协同过滤推荐：基于用户历史行为+偏好+自习室属性
     */
    private List<RecommendResultDTO> collaborativeRecommend(List<StudyRoom> rooms, UserProfile profile, RecommendRequestDTO req) {
        List<UserBehavior> behaviors = behaviorMapper.selectList(
            new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, req.getUserId())
                .orderByDesc(UserBehavior::getCreatedAt)
                .last("LIMIT 50"));

        Map<Long, Long> roomViewCount = behaviors.stream()
            .filter(b -> "VIEW".equals(b.getBehaviorType()))
            .collect(Collectors.groupingBy(UserBehavior::getTargetId, Collectors.counting()));

        return rooms.stream().map(r -> {
            long views = roomViewCount.getOrDefault(r.getId(), 0L);
            double score = 0.3 + 0.4 * (r.getAvailableSeats() / Math.max(r.getTotalSeats(), 1.0));
            if (profile.getPreferredCampus() != null
                && profile.getPreferredCampus().equals(r.getCampus())) {
                score += 0.2;
            }
            score += 0.1 * Math.min(views / 10.0, 1.0);

            List<String> reasons = new ArrayList<>();
            if (r.getAvailableSeats() > r.getTotalSeats() / 2) reasons.add("空闲座位充足");
            if (profile.getPreferredCampus() != null
                && profile.getPreferredCampus().equals(r.getCampus())) reasons.add("常去校区");
            if (views > 0) reasons.add("你曾浏览过");
            if (reasons.isEmpty()) reasons.add("综合推荐");

            return toResultDTO(r, BigDecimal.valueOf(Math.min(score, 1.0)), reasons);
        }).sorted((a, b) -> b.getMatchScore().compareTo(a.getMatchScore()))
          .limit(10)
          .collect(Collectors.toList());
    }

    private RecommendResultDTO toResultDTO(StudyRoom r, BigDecimal score, List<String> reasons) {
        try {
            List<String> facilities = objectMapper.readValue(
                r.getFacilities() != null ? r.getFacilities() : "[]",
                objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
            return RecommendResultDTO.builder()
                .roomId(r.getId()).roomName(r.getName())
                .campus(r.getCampus()).building(r.getBuilding())
                .seatCount(r.getAvailableSeats()).floor(r.getFloor()).totalSeats(r.getTotalSeats()).status(r.getStatus())
                .matchScore(score.setScale(4, RoundingMode.HALF_UP))
                .recommendReasons(reasons).facilities(facilities).build();
        } catch (Exception e) {
            return RecommendResultDTO.builder()
                .roomId(r.getId()).roomName(r.getName())
                .campus(r.getCampus()).building(r.getBuilding())
                .seatCount(r.getAvailableSeats()).floor(r.getFloor()).totalSeats(r.getTotalSeats()).status(r.getStatus()).matchScore(score)
                .recommendReasons(reasons).facilities(Collections.emptyList()).build();
        }
    }

    @Override
    @Transactional
    public void logBehavior(BehaviorLogDTO dto) {
        UserBehavior behavior = UserBehavior.builder()
            .userId(dto.getUserId()).behaviorType(dto.getBehaviorType())
            .targetType(dto.getTargetType()).targetId(dto.getTargetId())
            .sessionId(dto.getSessionId()).durationMs(dto.getDurationMs()).build();
        behaviorMapper.insert(behavior);
    }

    @Override
    @Transactional
    public void buildUserProfile(Long userId) {
        List<UserBehavior> behaviors = behaviorMapper.selectList(
            new LambdaQueryWrapper<UserBehavior>().eq(UserBehavior::getUserId, userId));
        if (behaviors.isEmpty()) return;

        UserProfile profile = profileMapper.selectOne(
            new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));
        if (profile == null) {
            profile = UserProfile.builder().userId(userId)
                .totalReservations(0).totalCompleted(0).isColdStart(0).build();
            profileMapper.insert(profile);
        }
        long reservations = behaviors.stream()
            .filter(b -> "RESERVE".equals(b.getBehaviorType())).count();
        profile.setTotalReservations((int) reservations);
        profile.setIsColdStart(0);
        profileMapper.updateById(profile);
    }
}
