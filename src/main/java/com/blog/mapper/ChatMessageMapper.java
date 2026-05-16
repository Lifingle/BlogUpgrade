package com.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    /**
     * 查询两个用户之间的聊天记录
     */
    @Select("SELECT * FROM chat_message " +
            "WHERE ((from_user_id = #{userId} AND to_user_id = #{otherUserId}) " +
            "OR (from_user_id = #{otherUserId} AND to_user_id = #{userId})) " +
            "AND is_deleted = 0 " +
            "ORDER BY create_time ASC")
    List<ChatMessage> selectMessagesBetweenUsers(@Param("userId") Integer userId,
                                                  @Param("otherUserId") Integer otherUserId);

    /**
     * 查询会话的聊天记录（分页）
     */
    @Select("SELECT * FROM chat_message " +
            "WHERE session_id = #{sessionId} AND is_deleted = 0 " +
            "ORDER BY create_time DESC " +
            "LIMIT #{limit} OFFSET #{offset}")
    List<ChatMessage> selectMessagesBySessionId(@Param("sessionId") Long sessionId,
                                                 @Param("limit") Integer limit,
                                                 @Param("offset") Integer offset);
}
