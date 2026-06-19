package com.csrs.ai.controller;

import com.csrs.ai.service.AnomalyService;
import com.csrs.common.core.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "AI异常检测") @RestController @RequestMapping("/api/v1/ai/anomaly") @RequiredArgsConstructor
public class AnomalyController {
    private final AnomalyService anomalyService;

    @Operation(summary = "异常检测(管理员)") @PostMapping("/detect")
    public R<?> detect(@RequestParam(required = false) Long userId) {
        if (userId != null) return R.ok(anomalyService.detectAnomalies(userId));
        anomalyService.batchDetect(); return R.ok();
    }

    @Operation(summary = "异常列表(管理员)") @GetMapping("/list")
    public R<?> list(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size,
                     @RequestParam(required = false) String type,
                     @RequestParam(required = false, defaultValue = "0") Integer status) {
        var result = anomalyService.listAnomalies(type, status, page, size);
        return R.ok(Map.of("records", result.getRecords(), "total", result.getTotal()));
    }

    @Operation(summary = "异常详情") @GetMapping("/{id}")
    public R<?> detail(@PathVariable Long id) {
        var detail = anomalyService.getAnomalyDetail(id);
        if (detail == null) return R.error("异常记录不存在");
        return R.ok(detail);
    }

    @Operation(summary = "审核异常") @PutMapping("/{id}/review")
    public R<Void> review(@PathVariable Long id,
                          @RequestParam(required = false, defaultValue = "CONFIRM") String action,
                          @RequestParam(required = false, defaultValue = "") String comment,
                          @RequestParam(required = false, defaultValue = "1") Long reviewerId) {
        anomalyService.reviewAnomaly(id, action, comment, reviewerId); return R.ok();
    }

    @Operation(summary = "预警统计") @GetMapping("/stats")
    public R<?> stats() {
        return R.ok(anomalyService.getStats());
    }
}
