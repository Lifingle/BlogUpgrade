package com.blog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("friend_apply")
public class FriendApply {
    @TableId(type = IdType.AUTO)
    private Long applyId;

    private Integer applicantId;

    private Integer targetUserId;

    private String applyMsg;

    /**
     * 状态：0待处理 1已同意 2已拒绝 3已过期
     */
    private Integer applyStatus;

    @TableField(insertStrategy = FieldStrategy.NEVER)
    private LocalDateTime createTime;

    private LocalDateTime handleTime;

    /**
     * 0未删除 1已删除
     */
    private Integer isDeleted;
}
