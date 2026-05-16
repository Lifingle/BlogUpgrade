package com.blog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("chat_session")
public class ChatSession {
    @TableId(type = IdType.AUTO)
    private Long sessionId;

    private Integer userId;

    private Integer otherUserId;

    private Long lastMsgId;

    private String lastMsgContent;

    private LocalDateTime lastMsgTime;

    private Integer unreadCount;

    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime updateTime;

    /**
     * 0正常 1已删除
     */
    private Integer isDeleted;
}
