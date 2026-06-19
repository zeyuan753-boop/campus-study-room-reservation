package com.csrs.attendance.controller;

import com.csrs.attendance.dto.AttendanceDTO;
import com.csrs.attendance.dto.CheckInDTO;
import com.csrs.attendance.dto.CheckOutDTO;
import com.csrs.attendance.service.AttendanceService;
import com.csrs.common.core.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "考勤管理")
@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @Operation(summary = "签到")
    @PostMapping("/check-in")
    public R<AttendanceDTO> checkIn(@Valid @RequestBody CheckInDTO dto) {
        return R.ok(attendanceService.checkIn(dto));
    }

    @Operation(summary = "签退")
    @PostMapping("/check-out")
    public R<AttendanceDTO> checkOut(@Valid @RequestBody CheckOutDTO dto) {
        return R.ok(attendanceService.checkOut(dto));
    }

    @Operation(summary = "我的考勤记录")
    @GetMapping("/my")
    public R<?> myRecords(@RequestParam Long userId,
                          @RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "10") int size) {
        return R.ok(attendanceService.getMyRecords(userId, page, size));
    }
}
