package com.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("blog_text")
public class BlogText {

    @TableId(value = "blog_id", type = IdType.AUTO)
    private Long blogId;

    private String bloggerName;

    private String blogTitle;

    private String blogTags;

    private String blogContent;

    private String blogImages;

    /** 首页列表摘要（不入库） */
    @TableField(exist = false)
    private String contentPreview;

    /** 首页列表封面，取 blog_images 首张（不入库） */
    @TableField(exist = false)
    private String listCoverUrl;
}
