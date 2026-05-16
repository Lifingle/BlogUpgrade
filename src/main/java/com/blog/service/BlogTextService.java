package com.blog.service;

import com.blog.entity.BlogText;
import com.blog.entity.User;

import java.util.List;

public interface BlogTextService {

    boolean publish(BlogText blogText);

    List<BlogText> listByBloggerName(String bloggerName);

    BlogText getOwnBlog(Long blogId, String bloggerName);

    boolean updateOwnBlog(BlogText blogText, String bloggerName);

    boolean deleteOwnBlog(Long blogId, String bloggerName);

    /**
     * 首页展示：按发布时间倒序（无发布时间字段时用 blog_id）取最新若干篇。
     */
    List<BlogText> listLatestForHome(int limit);

    /**
     * 按主键查询（用于登录用户阅读站内任意文章，不做作者校验）。
     */
    BlogText getById(Long blogId);

    /**
     * 根据用户名查询用户信息
     */
    User getUserByName(String name);
}
