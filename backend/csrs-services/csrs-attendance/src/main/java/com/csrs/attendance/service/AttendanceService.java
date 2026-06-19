package com.csrs.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.attendance.dto.AttendanceDTO;
import com.csrs.attendance.dto.CheckInDTO;
import com.csrs.attendance.dto.CheckOutDTO;

public interface AttendanceService {
    AttendanceDTO checkIn(CheckInDTO dto);
    AttendanceDTO checkOut(CheckOutDTO dto);
    Page<AttendanceDTO> getMyRecords(Long userId, int page, int size);
    void processNoShows();
}
