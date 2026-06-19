package com.csrs.ai.dto;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
@Data @Builder
public class RecommendResultDTO {
    private Long roomId; private String roomName; private String campus;
    private String building; private Integer floor; private Integer totalSeats;
    private Integer seatCount; private BigDecimal matchScore;
    private List<String> recommendReasons; private List<String> facilities;
    private Integer status;

    /** 兼容前端 RoomCard 使用的字段名 */
    public Long getId() { return roomId; }
    public String getName() { return roomName; }
    public Integer getAvailableSeats() { return seatCount; }
}