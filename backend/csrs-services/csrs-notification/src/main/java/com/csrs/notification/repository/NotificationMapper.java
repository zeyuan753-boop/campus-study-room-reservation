package com.csrs.notification.repository;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csrs.notification.domain.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;
@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {
    @Select("SELECT * FROM notification WHERE user_id = #{userId} AND status != 2 ORDER BY created_at DESC")
    List<Notification> findUnreadByUserId(@Param("userId") Long userId);
}