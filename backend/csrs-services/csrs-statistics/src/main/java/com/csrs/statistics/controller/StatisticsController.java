package com.csrs.statistics.controller;
import com.csrs.common.core.result.R;
import com.csrs.statistics.service.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@Tag(name = "数据统计") @RestController @RequestMapping("/api/v1/statistics") @RequiredArgsConstructor
public class StatisticsController {
    private final StatisticsService statisticsService;
    @Operation(summary = "数据看板") @GetMapping("/dashboard")
    public R<?> dashboard() { return R.ok(statisticsService.getDashboard()); }
    @Operation(summary = "每日汇总") @GetMapping("/daily")
    public R<?> daily(@RequestParam(required = false) String startDate, @RequestParam(required = false) String endDate) {
        LocalDate start = startDate != null ? LocalDate.parse(startDate) : LocalDate.now().minusDays(7);
        LocalDate end = endDate != null ? LocalDate.parse(endDate) : LocalDate.now();
        return R.ok(statisticsService.getDailySummary(start, end, "GLOBAL"));
    }
    @Operation(summary = "趋势数据") @GetMapping("/trend")
    public R<?> trend(@RequestParam String startDate, @RequestParam String endDate) {
        return R.ok(statisticsService.getDailySummary(LocalDate.parse(startDate), LocalDate.parse(endDate), "GLOBAL"));
    }
}