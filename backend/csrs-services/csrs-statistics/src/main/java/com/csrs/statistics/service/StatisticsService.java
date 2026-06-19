package com.csrs.statistics.service;
import com.csrs.statistics.dto.DashboardDTO;
import com.csrs.statistics.dto.DailySummaryDTO;
import java.time.LocalDate;
import java.util.List;

public interface StatisticsService {
    DashboardDTO getDashboard();
    List<DailySummaryDTO> getDailySummary(LocalDate start, LocalDate end, String scope);
    void generateDailyReport();
}