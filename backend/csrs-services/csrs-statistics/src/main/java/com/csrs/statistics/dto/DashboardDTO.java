package com.csrs.statistics.dto;
import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data @Builder
public class DashboardDTO {
    private Long todayReservations; private Long yesterdayReservations;
    private Long currentActive; private Long todayViolations; private Double seatUtilization;
    private List<TrendItem> reservationTrend; private List<HotRoom> topRooms;

    @Data @Builder
    public static class TrendItem { private String date; private Long count; }

    @Data @Builder
    public static class HotRoom { private Long id; private String name; private Long count; private String campus; }
}