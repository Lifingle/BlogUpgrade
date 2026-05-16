package com.blog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_friend")
public class UserFriend {
    @TableId(type = IdType.AUTO)
    private Long friendId;

    private Integer userId;

    private Integer friendUserId;

    private String friendRemark;

    /**
     * 0正常 1拉黑
     */
    private Integer isBlack;

    @TableField(insertStrategy = FieldStrategy.NEVER)
    private LocalDateTime createTime;

    /**
     * 0正常 1解除好友
     */
    private Integer isDeleted;
}
