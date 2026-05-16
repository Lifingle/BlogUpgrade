package com.blog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("chat_message")
public class ChatMessage {
    @TableId(type = IdType.AUTO)
    private Long msgId;

    private Long sessionId;

    private Integer fromUserId;

    private Integer toUserId;

    /**
     * 消息类型：1文本 2图片 3表情 4语音
     */
    private Integer msgType;

    /**
     * 消息内容/图片URL/表情编码
     */
    private String msgContent;

    /**
     * 状态：0发送中 1已发送 2已接收 3已读 4已撤回
     */
    private Integer msgStatus;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 0正常 1已删除
     */
    private Integer isDeleted;
}
