package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.ChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSession> {

    /**
     * 查询用户的所有会话（按最后消息时间降序）
     */
    @Select("SELECT * FROM chat_session " +
            "WHERE user_id = #{userId} AND is_deleted = 0 " +
            "ORDER BY last_msg_time DESC")
    List<ChatSession> selectSessionsByUserId(@Param("userId") Integer userId);

    /**
     * 查询两个用户之间的会话
     */
    @Select("SELECT * FROM chat_session " +
            "WHERE user_id = #{userId} AND other_user_id = #{otherUserId} AND is_deleted = 0")
    ChatSession selectSessionBetweenUsers(@Param("userId") Integer userId,
                                           @Param("otherUserId") Integer otherUserId);

    /**
     * 更新会话的最后消息信息
     */
    @Update("UPDATE chat_session SET " +
            "last_msg_id = #{lastMsgId}, " +
            "last_msg_content = #{lastMsgContent}, " +
            "last_msg_time = #{lastMsgTime} " +
            "WHERE session_id = #{sessionId}")
    int updateLastMsg(@Param("sessionId") Long sessionId,
                      @Param("lastMsgId") Long lastMsgId,
                      @Param("lastMsgContent") String lastMsgContent,
                      @Param("lastMsgTime") java.time.LocalDateTime lastMsgTime);

    /**
     * 增加未读消息数
     */
    @Update("UPDATE chat_session SET unread_count = unread_count + 1 " +
            "WHERE session_id = #{sessionId}")
    int incrementUnreadCount(@Param("sessionId") Long sessionId);

    /**
     * 清零未读消息数
     */
    @Update("UPDATE chat_session SET unread_count = 0 " +
            "WHERE session_id = #{sessionId}")
    int clearUnreadCount(@Param("sessionId") Long sessionId);
}
