package com.csrs.room.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 座位响应 DTO — 返回给前端的座位信息
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "座位信息响应")
public class SeatDTO {

    @Schema(description = "座位ID", example = "101")
    private Long id;

    @Schema(description = "所属自习室ID", example = "1")
    private Long roomId;

    @Schema(description = "座位编号", example = "A-3-05")
    private String seatNumber;

    @Schema(description = "排号", example = "3")
    private Integer seatRow;

    @Schema(description = "列号", example = "5")
    private Integer seatColumn;

    @Schema(description = "状态（1空闲/2已预约/3使用中/4维护）", example = "1")
    private Integer status;

    @Schema(description = "座位二维码签名", example = "QR_A305_20240612")
    private String qrCode;

    @Schema(description = "座位标签（如'3排5座'）", example = "3排5座")
    private String label;
}
