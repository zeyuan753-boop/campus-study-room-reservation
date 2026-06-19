package com.csrs.violation.controller;
import com.csrs.common.core.result.R;
import com.csrs.violation.dto.AppealDTO;
import com.csrs.violation.dto.CreateAppealDTO;
import com.csrs.violation.service.ViolationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "违规管理") @RestController @RequestMapping("/api/v1/violations") @RequiredArgsConstructor
public class ViolationController {
    private final ViolationService violationService;

    @Operation(summary = "我的违规列表") @GetMapping("/my")
    public R<?> myViolations(@RequestParam Long userId, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        return R.ok(violationService.getMyViolations(userId, page, size));
    }

    @Operation(summary = "违规详情") @GetMapping("/{id}")
    public R<?> detail(@PathVariable Long id) { return R.ok(violationService.getDetail(id)); }

    @Operation(summary = "提交申诉") @PostMapping("/appeals")
    public R<AppealDTO> appeal(@RequestParam Long userId, @Valid @RequestBody CreateAppealDTO dto) {
        return R.ok(violationService.createAppeal(userId, dto));
    }

    @Operation(summary = "违规列表(管理员)") @GetMapping
    public R<?> list(@RequestParam(required = false) String type, @RequestParam(required = false) Integer status, @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "10") int size) {
        return R.ok(violationService.listViolations(type, status, page, size));
    }

    @Operation(summary = "审核违规") @PutMapping("/{id}/review")
    public R<Void> review(@PathVariable Long id, @RequestBody java.util.Map<String, Object> body) {
        String action = (String) body.getOrDefault("action", "CONFIRM");
        String comment = (String) body.getOrDefault("comment", "");
        Long reviewerId = body.get("reviewerId") != null ? ((Number) body.get("reviewerId")).longValue() : 1L;
        Integer status = "CONFIRM".equals(action) ? 1 : 2;
        violationService.reviewViolation(id, status, comment, reviewerId); return R.ok();
    }
}