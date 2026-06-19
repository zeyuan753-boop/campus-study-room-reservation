package com.csrs.attendance.task;

import com.csrs.attendance.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时扫描考勤NoShow记录并发布违规事件
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AttendanceNoShowTask {

    private final AttendanceService attendanceService;

    /**
     * 每5分钟扫描一次过期未签到的考勤记录
     */
    @Scheduled(fixedRate = 300000)
    public void processNoShows() {
        try {
            attendanceService.processNoShows();
        } catch (Exception e) {
            log.error("考勤NoShow定时任务执行失败", e);
        }
    }
}
