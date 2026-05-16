package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.blog.entity.BlogText;
import com.blog.entity.User;
import com.blog.mapper.BlogTextMapper;
import com.blog.mapper.UserMapper;
import com.blog.service.BlogTextService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class BlogTextServiceImpl implements BlogTextService {

    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");

    @Autowired
    private BlogTextMapper blogTextMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public boolean publish(BlogText blogText) {
        return blogTextMapper.insert(blogText) > 0;
    }

    @Override
    public List<BlogText> listByBloggerName(String bloggerName) {
        LambdaQueryWrapper<BlogText> q = new LambdaQueryWrapper<>();
        q.eq(BlogText::getBloggerName, bloggerName)
                .orderByDesc(BlogText::getBlogId);
        List<BlogText> list = blogTextMapper.selectList(q);
        for (BlogText b : list) {
            b.setContentPreview(plainPreview(b.getBlogContent(), 200));
            b.setListCoverUrl(firstImageUrl(b.getBlogImages()));
        }
        return list;
    }

    @Override
    public BlogText getOwnBlog(Long blogId, String bloggerName) {
        LambdaQueryWrapper<BlogText> q = new LambdaQueryWrapper<>();
        q.eq(BlogText::getBlogId, blogId)
                .eq(BlogText::getBloggerName, bloggerName);
        return blogTextMapper.selectOne(q);
    }

    @Override
    public boolean updateOwnBlog(BlogText blogText, String bloggerName) {
        if (blogText == null || blogText.getBlogId() == null || bloggerName == null) {
            return false;
        }
        LambdaUpdateWrapper<BlogText> w = new LambdaUpdateWrapper<>();
        w.eq(BlogText::getBlogId, blogText.getBlogId())
                .eq(BlogText::getBloggerName, bloggerName)
                .set(BlogText::getBlogTitle, blogText.getBlogTitle())
                .set(BlogText::getBlogTags, blogText.getBlogTags())
                .set(BlogText::getBlogContent, blogText.getBlogContent())
                .set(BlogText::getBlogImages, blogText.getBlogImages());
        return blogTextMapper.update(null, w) > 0;
    }

    @Override
    public boolean deleteOwnBlog(Long blogId, String bloggerName) {
        if (blogId == null || bloggerName == null) {
            return false;
        }
        LambdaQueryWrapper<BlogText> q = new LambdaQueryWrapper<>();
        q.eq(BlogText::getBlogId, blogId).eq(BlogText::getBloggerName, bloggerName);
        return blogTextMapper.delete(q) > 0;
    }

    @Override
    public List<BlogText> listLatestForHome(int limit) {
        int safe = Math.min(Math.max(limit, 1), 50);
        LambdaQueryWrapper<BlogText> q = new LambdaQueryWrapper<>();
        q.orderByDesc(BlogText::getBlogId).last("LIMIT " + safe);
        List<BlogText> list = blogTextMapper.selectList(q);
        for (BlogText b : list) {
            b.setContentPreview(plainPreview(b.getBlogContent(), 200));
            b.setListCoverUrl(firstImageUrl(b.getBlogImages()));
        }
        return list;
    }

    @Override
    public BlogText getById(Long blogId) {
        if (blogId == null) {
            return null;
        }
        return blogTextMapper.selectById(blogId);
    }

    private static String plainPreview(String raw, int maxLen) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String noTags = HTML_TAG.matcher(raw).replaceAll(" ");
        noTags = noTags.replace('\n', ' ').replaceAll("\\s+", " ").trim();
        if (noTags.length() <= maxLen) {
            return noTags;
        }
        return noTags.substring(0, maxLen) + "…";
    }

    private static String firstImageUrl(String blogImages) {
        if (blogImages == null || blogImages.isBlank()) {
            return null;
        }
        for (String part : blogImages.split(",")) {
            String t = part == null ? "" : part.trim();
            if (!t.isEmpty()) {
                return t;
            }
        }
        return null;
    }

    @Override
    public User getUserByName(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        return userMapper.selectByUsername(name);
    }
}
