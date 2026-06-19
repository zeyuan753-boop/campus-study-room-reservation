package com.csrs.reservation.controller;

import com.csrs.common.core.result.R;
import com.csrs.reservation.dto.CreateReservationDTO;
import com.csrs.reservation.dto.ReservationDTO;
import com.csrs.reservation.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "预约管理")
@RestController
@RequestMapping("/api/v1/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @Operation(summary = "创建预约")
    @PostMapping
    public R<ReservationDTO> create(@RequestBody CreateReservationDTO dto) {
        return R.ok(reservationService.create(dto));
    }

    @Operation(summary = "取消预约")
    @DeleteMapping("/{id}")
    public R<ReservationDTO> cancel(@PathVariable Long id, @RequestParam Long userId) {
        return R.ok(reservationService.cancel(id, userId));
    }

    @Operation(summary = "查询预约详情")
    @GetMapping("/{id}")
    public R<ReservationDTO> getById(@PathVariable Long id) {
        return R.ok(reservationService.getById(id));
    }

    @Operation(summary = "我的预约列表")
    @GetMapping("/my")
    public R<?> myReservations(@RequestParam Long userId,
                                @RequestParam(defaultValue = "1") int page,
                                @RequestParam(defaultValue = "10") int size) {
        return R.ok(reservationService.pageMyReservations(userId, page, size));
    }
}
