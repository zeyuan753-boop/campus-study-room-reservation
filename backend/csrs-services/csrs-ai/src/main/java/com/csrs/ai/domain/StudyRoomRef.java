package com.csrs.ai.domain;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("study_room")
public class StudyRoomRef {
    @TableId(type = IdType.AUTO) private Long id;
    private String name; private String campus; private String building;
    private Integer floor; private Integer totalSeats; private Integer availableSeats;
    private Integer status; private String facilities; private String description;
    private BigDecimal longitude; private BigDecimal latitude;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updatedAt;
}
