package com.blog.controller;

import com.blog.common.Result;
import com.blog.entity.User;
import com.blog.mapper.UserMapper;
import com.blog.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Controller
@RestController
@RequestMapping
public class UserController {
    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper;

    @GetMapping("/select")
    public List<User> select(){
        List<User> userList = userService.findAll();
        return userList;
    }

    @GetMapping("/select1")
    public List<User> select1(){
        List<User> userList1 = userMapper.selectList(null);
        return userList1;
    }

    @GetMapping("/select2")
    public List<User> select2(){
        List<User> users = userService.selectMan();
        return users;
    }


    //用户修改个人信息
    @PostMapping("/update")
    public Result<?> updateInfo(@RequestBody User user, HttpSession session){
        try {
            User currentUser = (User) session.getAttribute("user");
            if (currentUser == null) {
                return Result.error("用户未登录");
            }

            user.setId(user.getId());

            boolean success = userService.updateInfo(user);
            if (!success) {
                return Result.error("更新失败，请重试");
            }

            User updateUser = userService.getById(user.getId());
            session.setAttribute("user", updateUser);
            return Result.success("个人信息更新成功");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("邮箱或电话号码已经存在");
        }
    }


    // 新增：头像上传接口
    @PostMapping("/upload/avatar")
    public Result<?> uploadAvatar(@RequestParam("file") MultipartFile file,
                                  @RequestParam("userId") Long userId,
                                  HttpSession session) {
        try {
            // 1. 校验用户是否登录
            User currentUser = (User) session.getAttribute("user");
            if (currentUser == null || !currentUser.getId().equals(userId)) {
                return Result.error("用户未登录或无权限操作");
            }

            // 2. 调用服务层上传并更新头像
            String avatarPath = userService.updateAvatar(userId, file);

            // 3. 更新session中的用户信息
            currentUser.setImages(avatarPath);
            session.setAttribute("user", currentUser);

            return Result.success(avatarPath, "头像上传成功");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("头像上传失败：" + e.getMessage());
        }
    }
}
