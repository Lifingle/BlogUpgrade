package com.blog.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.entity.User;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
@Mapper
public interface UserMapper extends BaseMapper<User> {
    List<User> findAll();

    User selectByUsername(String username);

    User selectByEmail(String email);

    User selectByPhone(String phone);

    Integer selectRoleByName(String  name);

    /**
     * 首页 TOP_RUNNERS：查询所有用户及其博客文章数量，按文章数降序排列
     */
    List<User> selectUsersWithBlogCount();

    /**
     * 根据account_id查询用户
     */
    User selectByAccountId(String accountId);
}
