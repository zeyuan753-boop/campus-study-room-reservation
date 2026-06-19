package com.csrs.reservation.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.reservation.domain.Reservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {

    /** 检测座位在指定日期和时段是否冲突 */
    @Select("SELECT COUNT(*) FROM reservation WHERE seat_id = #{seatId}" +
            " AND reservation_date = #{date} AND status IN (0, 1)" +
            " AND NOT (end_time <= #{startTime} OR start_time >= #{endTime})")
    int countConflicts(@Param("seatId") Long seatId, @Param("date") LocalDate date,
                       @Param("startTime") LocalTime startTime, @Param("endTime") LocalTime endTime);

    /** 查询用户当日有效预约数 */
    @Select("SELECT COUNT(*) FROM reservation WHERE user_id = #{userId}" +
            " AND reservation_date = #{date} AND status IN (0, 1)")
    int countTodayReservations(@Param("userId") Long userId, @Param("date") LocalDate date);

    /** 查询用户指定日期的预约列表 */
    @Select("SELECT * FROM reservation WHERE user_id = #{userId}" +
            " AND reservation_date = #{date} ORDER BY start_time")
    List<Reservation> findByUserIdAndDate(@Param("userId") Long userId, @Param("date") LocalDate date);

    /** 查询即将过期未签到的预约（签到窗口期结束的） */
    @Select("SELECT * FROM reservation WHERE status = 0" +
            " AND reservation_date = CURDATE()" +
            " AND ADDTIME(start_time, '00:15:00') <= CURTIME()")
    List<Reservation> findExpiredUncheckedIn();

    /** 查询使用中但未签退的预约 */
    @Select("SELECT * FROM reservation WHERE status = 1" +
            " AND reservation_date = CURDATE() AND end_time <= CURTIME()")
    List<Reservation> findExpiredUncheckedOut();

    /** 查询用户指定时间之后的预约（用于特征工程） */
    @Select("SELECT * FROM reservation WHERE user_id = #{userId} AND created_at >= #{since} ORDER BY created_at")
    List<Reservation> findByUserIdSince(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    /** 查询用户指定时间之后取消的预约数 */
    @Select("SELECT COUNT(*) FROM reservation WHERE user_id = #{userId} AND created_at >= #{since} AND status = 3")
    int countCancelledSince(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    /** 查询所有在指定时间之后创建的预约（用于批量特征工程） */
    @Select("SELECT * FROM reservation WHERE created_at >= #{since} ORDER BY user_id, created_at")
    List<Reservation> findAllSince(@Param("since") LocalDateTime since);
}
