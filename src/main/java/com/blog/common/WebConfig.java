package com.blog.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    // 头像上传的物理路径（根据你的实际路径调整）
    @Value("${avatar.upload.path:D:/XXX/x5/Blog/src/main/resources/static/images/}")
    private String avatarUploadPath;

    @Value("${blog.text-images.path:D:/XXX/x5/Blog/src/main/resources/static/textavatar/}")
    private String blogTextImageUploadPath;

    // 配置静态资源映射，让前端能访问上传的头像
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/images/**")
                .addResourceLocations("file:" + normalizeFileLocation(avatarUploadPath));
        registry.addResourceHandler("/textavatar/**")
                .addResourceLocations("file:" + normalizeFileLocation(blogTextImageUploadPath));
    }

    private static String normalizeFileLocation(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }
        return path.endsWith("/") ? path : path + "/";
    }
}