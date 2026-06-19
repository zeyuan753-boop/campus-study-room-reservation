package com.csrs.violation.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csrs.common.core.exception.BusinessException;
import com.csrs.violation.domain.Appeal;
import com.csrs.violation.domain.Violation;
import com.csrs.violation.dto.AppealDTO;
import com.csrs.violation.dto.CreateAppealDTO;
import com.csrs.violation.dto.ViolationCreateDTO;
import com.csrs.violation.dto.ViolationDTO;
import com.csrs.violation.repository.AppealMapper;
import com.csrs.violation.repository.ViolationMapper;
import com.csrs.violation.service.ViolationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j @Service @RequiredArgsConstructor
public class ViolationServiceImpl implements ViolationService {
    private final ViolationMapper violationMapper;
    private final AppealMapper appealMapper;
    private final RabbitTemplate rabbitTemplate;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Page<ViolationDTO> getMyViolations(Long userId, int page, int size) {
        LambdaQueryWrapper<Violation> w = new LambdaQueryWrapper<>();
        w.eq(Violation::getUserId, userId).orderByDesc(Violation::getCreatedAt);
        Page<Violation> result = violationMapper.selectPage(new Page<>(page, size), w);
        List<ViolationDTO> enriched = enrichWithUserInfo(
            result.getRecords().stream().map(this::toDTO).collect(Collectors.toList()));
        Page<ViolationDTO> dtoPage = new Page<>(page, size, result.getTotal());
        dtoPage.setRecords(enriched);
        return dtoPage;
    }

    @Override
    public ViolationDTO getDetail(Long id) {
        Violation v = violationMapper.selectById(id);
        if (v == null) throw new BusinessException(6001, "违规记录不存在");
        ViolationDTO dto = toDTO(v);
        // 补充用户信息
        try {
            Map<String, Object> user = jdbcTemplate.queryForMap(
                "SELECT real_name, student_id FROM sys_user WHERE id = ? LIMIT 1", v.getUserId());
            dto.setUserName((String) user.get("real_name"));
            dto.setStudentNo((String) user.get("student_id"));
        } catch (Exception ignored) {}
        return dto;
    }

    @Override @Transactional
    public AppealDTO createAppeal(Long userId, CreateAppealDTO dto) {
        Violation v = violationMapper.selectById(dto.getViolationId());
        if (v == null) throw new BusinessException(6001, "违规记录不存在");
        if (v.getStatus() != 0 && v.getStatus() != 1) throw new BusinessException(6002, "当前状态不可申诉");
        Appeal appeal = Appeal.builder().violationId(dto.getViolationId()).userId(userId)
            .reason(dto.getReason()).evidenceUrls(dto.getEvidenceUrls()).status(0).build();
        appealMapper.insert(appeal); v.setStatus(2); violationMapper.updateById(v);
        return AppealDTO.builder().id(appeal.getId()).violationId(appeal.getViolationId())
            .userId(appeal.getUserId()).reason(appeal.getReason())
            .status(appeal.getStatus()).createdAt(appeal.getCreatedAt()).build();
    }

    @Override
    public Page<ViolationDTO> listViolations(String type, Integer status, int page, int size) {
        // 使用 JOIN 查询获取完整违规信息（含用户名、学号、自习室名）
        StringBuilder sql = new StringBuilder(
            "SELECT v.*, u.real_name as user_name, u.student_id as student_no, " +
            "sr.name as room_name, rv.seat_id as seat_id, sr.id as room_id " +
            "FROM violation v " +
            "LEFT JOIN sys_user u ON v.user_id = u.id " +
            "LEFT JOIN reservation rv ON v.reservation_id = rv.id " +
            "LEFT JOIN study_room sr ON rv.room_id = sr.id WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (StringUtils.hasText(type)) {
            sql.append(" AND v.violation_type = ?"); params.add(type);
        }
        if (status != null) {
            sql.append(" AND v.status = ?"); params.add(status);
        }

        // 获取总数
        String countSql = "SELECT COUNT(*) FROM (" + sql.toString() + ") t";
        long total = jdbcTemplate.queryForObject(countSql, Long.class, params.toArray());

        // 分页查询
        sql.append(" ORDER BY v.created_at DESC LIMIT ? OFFSET ?");
        params.add(size); params.add((page - 1) * size);

        List<ViolationDTO> records = new ArrayList<>();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        for (Map<String, Object> row : rows) {
            ViolationDTO dto = ViolationDTO.builder()
                .id(toLong(row.get("id")))
                .userId(toLong(row.get("user_id")))
                .reservationId(toLong(row.get("reservation_id")))
                .userName((String) row.get("user_name"))
                .studentNo((String) row.get("student_no"))
                .roomName((String) row.get("room_name"))
                .roomId(toLong(row.get("room_id")))
                .seatId(toLong(row.get("seat_id")))
                .violationType((String) row.get("violation_type"))
                .source((String) row.get("source"))
                .description((String) row.get("description"))
                .creditDeduction(toInt(row.get("credit_deduction")))
                .deductedScore(toInt(row.get("credit_deduction")))
                .discoverySource((String) row.get("source"))
                .status(toInt(row.get("status")))
                .aiAnomalyId(toLong(row.get("ai_anomaly_id")))
                .reviewComment((String) row.get("review_comment"))
                .createdAt(row.get("created_at") instanceof LocalDateTime ?
                    (LocalDateTime) row.get("created_at") : null)
                .build();
            records.add(dto);
        }

        Page<ViolationDTO> dtoPage = new Page<>(page, size, total);
        dtoPage.setRecords(records);
        return dtoPage;
    }

    @Override @Transactional
    public void reviewViolation(Long id, Integer status, String comment, Long reviewerId) {
        Violation v = violationMapper.selectById(id);
        if (v == null) throw new BusinessException(6001, "违规记录不存在");
        v.setStatus(status); v.setReviewComment(comment);
        v.setReviewedBy(reviewerId); v.setReviewedAt(LocalDateTime.now());
        violationMapper.updateById(v);
    }

    @Override @Transactional
    public ViolationDTO createViolation(ViolationCreateDTO dto) {
        Violation v = Violation.builder()
            .userId(dto.getUserId())
            .reservationId(dto.getReservationId())
            .violationType(dto.getViolationType())
            .source(dto.getSource())
            .description(dto.getDescription())
            .creditDeduction(dto.getCreditDeduction())
            .status(0)
            .aiAnomalyId(dto.getAiAnomalyId())
            .build();
        violationMapper.insert(v);
        log.info("违规记录创建: id={}, userId={}, type={}, deduction={}",
            v.getId(), v.getUserId(), v.getViolationType(), v.getCreditDeduction());

        // 发布事件到 violation.queue（由 ViolationEventHandler 处理信用分扣减和通知）
        Map<String, Object> event = new HashMap<>();
        event.put("violationId", v.getId());
        event.put("userId", v.getUserId());
        event.put("violationType", v.getViolationType());
        event.put("description", v.getDescription());
        event.put("creditDeduction", v.getCreditDeduction());
        event.put("reservationId", v.getReservationId());
        rabbitTemplate.convertAndSend("csrs.exchange", "violation.created", event);

        return toDTO(v);
    }

    // ==================== 内部方法 ====================

    private List<ViolationDTO> enrichWithUserInfo(List<ViolationDTO> dtos) {
        if (dtos.isEmpty()) return dtos;
        for (ViolationDTO dto : dtos) {
            try {
                Map<String, Object> user = jdbcTemplate.queryForMap(
                    "SELECT real_name, student_id FROM sys_user WHERE id = ? LIMIT 1", dto.getUserId());
                dto.setUserName((String) user.get("real_name"));
                dto.setStudentNo((String) user.get("student_id"));
            } catch (Exception ignored) {}
        }
        return dtos;
    }

    private ViolationDTO toDTO(Violation v) {
        return ViolationDTO.builder()
            .id(v.getId()).userId(v.getUserId()).reservationId(v.getReservationId())
            .violationType(v.getViolationType()).source(v.getSource())
            .description(v.getDescription()).creditDeduction(v.getCreditDeduction())
            .deductedScore(v.getCreditDeduction())
            .discoverySource(v.getSource())
            .status(v.getStatus()).aiAnomalyId(v.getAiAnomalyId())
            .reviewComment(v.getReviewComment())
            .reviewedBy(v.getReviewedBy()).reviewedAt(v.getReviewedAt())
            .createdAt(v.getCreatedAt())
            .build();
    }

    private Long toLong(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Number n) return n.longValue();
        try { return Long.parseLong(obj.toString()); } catch (NumberFormatException e) { return null; }
    }

    private Integer toInt(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Number n) return n.intValue();
        try { return Integer.parseInt(obj.toString()); } catch (NumberFormatException e) { return null; }
    }
}
