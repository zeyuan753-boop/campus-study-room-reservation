package com.csrs.statistics.task;
import com.csrs.statistics.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j @Component @RequiredArgsConstructor
public class StatisticsScheduleTask {
    private final StatisticsService statisticsService;
    @Scheduled(cron = "0 59 23 * * ?")
    public void generateDailyReport() { statisticsService.generateDailyReport(); }
}