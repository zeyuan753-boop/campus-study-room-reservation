package com.csrs.ai.controller;
import com.csrs.ai.dto.BehaviorLogDTO;
import com.csrs.ai.dto.RecommendRequestDTO;
import com.csrs.ai.service.RecommendService;
import com.csrs.common.core.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "AI智能推荐") @RestController @RequestMapping("/api/v1/ai") @RequiredArgsConstructor
public class RecommendController {
    private final RecommendService recommendService;

    @Operation(summary = "获取AI推荐") @GetMapping("/recommend")
    public R<?> recommend(@RequestParam Long userId, @RequestParam(required = false) java.math.BigDecimal lat, @RequestParam(required = false) java.math.BigDecimal lng) {
        RecommendRequestDTO req = new RecommendRequestDTO();
        req.setUserId(userId); req.setLatitude(lat); req.setLongitude(lng);
        return R.ok(recommendService.recommend(req));
    }

    @Operation(summary = "记录用户行为") @PostMapping("/behavior")
    public R<Void> logBehavior(@RequestBody BehaviorLogDTO dto) {
        recommendService.logBehavior(dto); return R.ok();
    }

    @Operation(summary = "推荐历史") @GetMapping("/recommend/history")
    public R<?> history(@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        return R.ok("查询成功");
    }
}