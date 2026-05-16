package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.FriendApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface FriendApplyMapper extends BaseMapper<FriendApply> {

    /**
     * 查询用户收到的好友申请（待处理）
     */
    @Select("SELECT * FROM friend_apply " +
            "WHERE target_user_id = #{userId} AND apply_status = 0 AND is_deleted = 0 " +
            "ORDER BY create_time DESC")
    List<FriendApply> selectPendingApplies(@Param("userId") Integer userId);

    /**
     * 查询用户发出的好友申请
     */
    @Select("SELECT * FROM friend_apply " +
            "WHERE applicant_id = #{applicantId} AND target_user_id = #{targetUserId} AND is_deleted = 0")
    FriendApply selectApplyBetweenUsers(@Param("applicantId") Integer applicantId,
                                         @Param("targetUserId") Integer targetUserId);

    /**
     * 更新申请状态
     */
    @Update("UPDATE friend_apply SET apply_status = #{status}, handle_time = #{handleTime} " +
            "WHERE apply_id = #{applyId}")
    int updateApplyStatus(@Param("applyId") Long applyId,
                          @Param("status") Integer status,
                          @Param("handleTime") LocalDateTime handleTime);
}
