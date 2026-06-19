package com.csrs.room.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.room.domain.StudyRoom;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 自习室数据访问层 — 继承 MyBatis Plus BaseMapper，提供自习室专用查询
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Mapper
public interface StudyRoomMapper extends BaseMapper<StudyRoom> {

    /**
     * 根据校区和楼栋查询开放的自习室列表
     *
     * @param campus   校区名称（可选）
     * @param building 楼栋名称（可选）
     * @return 匹配的自习室列表
     */
    @Select("<script>" +
            "SELECT * FROM study_room WHERE status = 1" +
            "<if test='campus != null and campus != \"\"'> AND campus = #{campus}</if>" +
            "<if test='building != null and building != \"\"'> AND building = #{building}</if>" +
            " ORDER BY available_seats DESC" +
            "</script>")
    List<StudyRoom> findOpenRooms(@Param("campus") String campus, @Param("building") String building);

    /**
     * 查询指定校区内所有自习室（含不同状态）
     *
     * @param campus 校区名称
     * @return 该校区所有自习室列表
     */
    @Select("SELECT * FROM study_room WHERE campus = #{campus} ORDER BY building, floor")
    List<StudyRoom> findByCampus(@Param("campus") String campus);

    /**
     * 模糊搜索自习室名称
     *
     * @param keyword 关键词
     * @return 名称匹配的自习室列表
     */
    @Select("SELECT * FROM study_room WHERE name LIKE CONCAT('%', #{keyword}, '%') AND status = 1")
    List<StudyRoom> searchByName(@Param("keyword") String keyword);

    /**
     * 统计各校区的自习室数量
     *
     * @return 校区名称和自习室数量
     */
    @Select("SELECT campus, COUNT(*) as cnt FROM study_room WHERE status = 1 GROUP BY campus")
    List<java.util.Map<String, Object>> countByCampus();
}
