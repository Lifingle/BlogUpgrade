package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.UserFriend;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface UserFriendMapper extends BaseMapper<UserFriend> {

    /**
     * 查询用户的好友列表
     */
    @Select("SELECT * FROM user_friend " +
            "WHERE user_id = #{userId} AND is_deleted = 0 AND is_black = 0")
    List<UserFriend> selectFriendsByUserId(@Param("userId") Integer userId);

    /**
     * 查询两个用户是否是好友
     */
    @Select("SELECT * FROM user_friend " +
            "WHERE user_id = #{userId} AND friend_user_id = #{friendUserId} AND is_deleted = 0")
    UserFriend selectFriendRelation(@Param("userId") Integer userId,
                                     @Param("friendUserId") Integer friendUserId);

    /**
     * 更新好友备注
     */
    @Update("UPDATE user_friend SET friend_remark = #{remark} " +
            "WHERE user_id = #{userId} AND friend_user_id = #{friendUserId}")
    int updateFriendRemark(@Param("userId") Integer userId,
                           @Param("friendUserId") Integer friendUserId,
                           @Param("remark") String remark);

    /**
     * 拉黑/取消拉黑好友
     */
    @Update("UPDATE user_friend SET is_black = #{isBlack} " +
            "WHERE user_id = #{userId} AND friend_user_id = #{friendUserId}")
    int updateBlackStatus(@Param("userId") Integer userId,
                          @Param("friendUserId") Integer friendUserId,
                          @Param("isBlack") Integer isBlack);
}
