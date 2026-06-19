package com.csrs.room.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.room.domain.Seat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 座位数据访问层 — 继承 MyBatis Plus BaseMapper，提供座位专用查询
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Mapper
public interface SeatMapper extends BaseMapper<Seat> {

    /**
     * 查询指定自习室的所有座位
     *
     * @param roomId 自习室 ID
     * @return 该自习室的所有座位列表
     */
    @Select("SELECT * FROM seat WHERE room_id = #{roomId} ORDER BY seat_row, seat_column")
    List<Seat> findByRoom(@Param("roomId") Long roomId);

    /**
     * 查询指定自习室的空闲座位列表
     *
     * @param roomId 自习室 ID
     * @return 空闲状态的座位列表
     */
    @Select("SELECT * FROM seat WHERE room_id = #{roomId} AND status = 1 ORDER BY seat_row, seat_column")
    List<Seat> findAvailableByRoom(@Param("roomId") Long roomId);

    /**
     * 统计指定自习室的空闲座位数
     *
     * @param roomId 自习室 ID
     * @return 空闲座位数量
     */
    @Select("SELECT COUNT(*) FROM seat WHERE room_id = #{roomId} AND status = 1")
    int countAvailableByRoom(@Param("roomId") Long roomId);

    /**
     * 批量更新座位状态
     *
     * @param roomId  自习室 ID
     * @param status  目标状态
     * @return 更新的行数
     */
    @Update("UPDATE seat SET status = #{status} WHERE room_id = #{roomId}")
    int updateStatusByRoom(@Param("roomId") Long roomId, @Param("status") Integer status);

    /**
     * 根据座位编号和自习室ID精确查询座位
     *
     * @param roomId     自习室 ID
     * @param seatNumber 座位编号
     * @return 匹配的座位，未找到返回 null
     */
    @Select("SELECT * FROM seat WHERE room_id = #{roomId} AND seat_number = #{seatNumber}")
    Seat findByRoomAndNumber(@Param("roomId") Long roomId, @Param("seatNumber") String seatNumber);

    @org.apache.ibatis.annotations.Delete("DELETE FROM seat WHERE room_id = #{roomId}")
    int deleteByRoomId(@Param("roomId") Long roomId);
}
