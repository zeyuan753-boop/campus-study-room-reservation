package com.csrs.ai.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
@TableName("user_profile")
public class UserProfile {
    @TableId(type = IdType.AUTO) private Long id;
    private Long userId; private String preferredCampus; private String preferredFacilities;
    private Integer avgDuration; private String peakHours;
    private Integer totalReservations; private Integer totalCompleted;
    private String similarityVector; private Integer isColdStart;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updatedAt;
}