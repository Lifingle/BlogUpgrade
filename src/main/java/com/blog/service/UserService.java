package com.blog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.blog.entity.User;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface UserService extends IService<User> {
    List<User> findAll();

    List<User> selectMan();


    //用户注册
    Integer register(User user);

    //用户登录
    User login(String username, String password);

    //管理员登录
    User adminlogin(String username, String password);

    boolean updateInfo(User user);

    // 新增：更新用户头像
    String updateAvatar(Long userId, MultipartFile file) throws Exception;

    /**
     * 首页 TOP_RUNNERS：查询所有用户及其博客数量，按博客数降序排列
     */
    List<User> getUsersWithBlogCount();
}
