package com.csrs.statistics.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csrs.statistics.domain.DailySummary;
import com.csrs.statistics.dto.DashboardDTO;
import com.csrs.statistics.dto.DailySummaryDTO;
import com.csrs.statistics.repository.DailySummaryMapper;
import com.csrs.statistics.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j @Service @RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {
    private final DailySummaryMapper summaryMapper;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public DashboardDTO getDashboard() {
        LocalDate today = LocalDate.now();
        // 直接查询真实数据
        Long todayRes = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM reservation WHERE reservation_date = ?", Long.class, today);
        Long yesterdayRes = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM reservation WHERE reservation_date = ?", Long.class, today.minusDays(1));
        Long active = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM reservation WHERE reservation_date = ? AND status IN (0,1)", Long.class, today);
        Long violations = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM violation WHERE DATE(created_at) = ?", Long.class, today);

        // 座位利用率
        Double utilization = 0.0;
        try {
            Integer totalSeats = jdbcTemplate.queryForObject("SELECT COALESCE(SUM(total_seats),0) FROM study_room WHERE status=1", Integer.class);
            Integer usedSeats = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reservation WHERE reservation_date = ?", Integer.class, today);
            if (totalSeats != null && totalSeats > 0 && usedSeats != null) {
                utilization = Math.min(100.0, usedSeats * 100.0 / totalSeats);
            }
        } catch (Exception e) { log.warn("计算利用率失败: {}", e.getMessage()); }

        // 趋势(近7天)
        List<DashboardDTO.TrendItem> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            Long c = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reservation WHERE reservation_date = ?", Long.class, d);
            trend.add(DashboardDTO.TrendItem.builder().date(d.toString()).count(c != null ? c : 0L).build());
        }

        // 热门自习室
        List<DashboardDTO.HotRoom> topRoomsList = jdbcTemplate.queryForList(
            "SELECT r.id, r.name, r.campus, COUNT(*) as cnt FROM reservation res JOIN study_room r ON res.room_id=r.id GROUP BY r.id, r.name, r.campus ORDER BY cnt DESC LIMIT 5")
            .stream().map(row -> DashboardDTO.HotRoom.builder()
                .id(((Number)row.get("id")).longValue())
                .name((String)row.get("name"))
                .campus((String)row.get("campus"))
                .count(((Number)row.get("cnt")).longValue())
                .build()).collect(Collectors.toList());

        return DashboardDTO.builder()
            .todayReservations(todayRes != null ? todayRes : 0L)
            .yesterdayReservations(yesterdayRes != null ? yesterdayRes : 0L)
            .currentActive(active != null ? active : 0L)
            .todayViolations(violations != null ? violations : 0L)
            .seatUtilization(utilization)
            .reservationTrend(trend)
            .topRooms(topRoomsList)
            .build();
    }

    @Override
    public List<DailySummaryDTO> getDailySummary(LocalDate start, LocalDate end, String scope) {
        LambdaQueryWrapper<DailySummary> w = new LambdaQueryWrapper<>();
        w.between(DailySummary::getStatDate, start, end);
        if (scope != null) w.eq(DailySummary::getStatScope, scope);
        w.orderByAsc(DailySummary::getStatDate);
        return summaryMapper.selectList(w).stream().map(s -> DailySummaryDTO.builder()
            .statDate(s.getStatDate()).statScope(s.getStatScope()).scopeId(s.getScopeId())
            .totalReservations(s.getTotalReservations()).totalCheckins(s.getTotalCheckins())
            .totalNoshows(s.getTotalNoshows()).avgOccupancyRate(s.getAvgOccupancyRate())
            .peakHour(s.getPeakHour()).build()).collect(java.util.stream.Collectors.toList());
    }

    @Override
    public void generateDailyReport() { log.info("生成每日统计报表: {}", LocalDate.now()); }
}
