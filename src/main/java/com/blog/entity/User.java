package com.blog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String accountId;

    private String name;

    private String sex;

    private String pwd;

    private String phone;

    private String email;

    private String address;

    private String hobby;

    private String images;

    private Integer role;

    /** 非数据库字段 — 博客文章数量（首页 TOP_RUNNERS 展示用） */
    @TableField(exist = false)
    private Integer blogCount;

    // 插入时忽略该字段，由数据库默认值填充
    @TableField(insertStrategy = FieldStrategy.NEVER)
    private LocalDateTime createTime;


    // 插入时忽略该字段，更新时自动填充（或也设为NEVER）
    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime updateTime;
}
