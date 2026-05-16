package com.blog.controller;

import com.blog.entity.User;
import com.blog.service.BlogTextService;
import com.blog.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/blog")
public class LoginAndRegisterController {

    @Autowired
    private UserService userService;

    @Autowired
    private BlogTextService blogTextService;

    private static final int HOME_BLOG_PAGE_SIZE = 20;

    @RequestMapping("/login")
    public String login() {
        return "login";
    }

    @RequestMapping("/register")
    public String register() {
        return "register";
    }
//    //用户注册
//    @PostMapping("/register")
//    public String register(User user, Model model){
//        boolean result = userService.register(user);
//        if (result==true){
//            //成功
//            return "login";
//        }else
//        {
//            //失败
//            return "register";
//        }
//    }
//
//    // 处理登录请求
//    @PostMapping("/login")
//    public String login(@RequestParam String name,
//                        @RequestParam String pwd,
//                        Model model) {
//        // 调用登录方法
//        User user = userService.login(name, pwd);
//        if (user != null) {
//            // 登录成功，跳转到首页并展示用户信息
//            model.addAttribute("user", user);
//            return "index";  // 对应templates/index.html
//        } else {
//            // 登录失败，返回登录页并提示
//            model.addAttribute("msg", "用户名或密码错误！");
//            return "login";
//        }
//    }

    // 首页（需登录后访问）
    @GetMapping("/index")
    public String index(HttpSession session, Model model) {
        if (session.getAttribute("user") == null) {
            return "redirect:/blog/login";
        }
        model.addAttribute("latestBlogs", blogTextService.listLatestForHome(HOME_BLOG_PAGE_SIZE));
        model.addAttribute("topUsers", userService.getUsersWithBlogCount());
        return "index";
    }

    // 登出
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/blog/login";
    }


    //用户注册
    @PostMapping("/register")
    public String register(User user, Model model) {
        Integer result = userService.register(user);
        if (result == 3) {
            //成功，跳转到登录页并提示
            model.addAttribute("msg", "注册成功，请登录");
            return "login";
        } else if (result == 0) {
            //失败，返回注册页并提示
            model.addAttribute("msg", "用户名已存在，注册失败");
            return "register";
        } else if (result == 1) {
            model.addAttribute("msg", "邮箱已存在，注册失败");
            return "register";
        } else if (result == 2) {
            model.addAttribute("msg", "电话号码已存在，注册失败");
            return "register";
        } else {
            model.addAttribute("msg", "注册失败,请联系管理员");
            return "register";
        }
    }

    // 处理登录请求
    @PostMapping("/login")
    public String login(@RequestParam String name,
                        @RequestParam String pwd,
                        Model model,
                        HttpSession session) {
        try {
            // 1. 调用登录方法
            User currentuser = userService.login(name, pwd);

            // 2. 先判断是否登录成功（核心修复：避免空指针）
            if (currentuser == null) {
                model.addAttribute("msg", "用户名或密码错误！");
                return "login"; // 直接返回登录页，提示错误
            }

            // 3. 登录成功，获取完整用户信息（原逻辑保留）
            Object inform = userService.getById(currentuser.getId());
            session.setAttribute("user", inform);
            model.addAttribute("latestBlogs", blogTextService.listLatestForHome(HOME_BLOG_PAGE_SIZE));
            model.addAttribute("topUsers", userService.getUsersWithBlogCount());
            return "index";  // 登录成功跳转到首页
        } catch (Exception e) {
            // 4. 捕获其他异常，友好提示
            model.addAttribute("msg", "登录出错，请稍后重试！");
            e.printStackTrace(); // 控制台打印异常，便于排查
            return "login";
        }
    }


    //管理员登录页
    @RequestMapping("/adminlogin")
    public String admin() {
        return "adminlogin";
    }

    // 处理管理员登录请求
    @PostMapping("/adminlogin")
    public String adminlogin(@RequestParam String name,
                        @RequestParam String pwd,
                        Model model,
                        HttpSession session) {
        // 调用登录方法
        User currentAdmin = userService.adminlogin(name, pwd);
        if (currentAdmin != null) {
            // 登录成功，跳转到首页并展示用户信息
            Object informAdmin = userService.getById(currentAdmin.getId());
            session.setAttribute("user", informAdmin);
            return "adminindex";  // 对应templates/index.html
        } else {
            // 登录失败，返回登录页并提示
            model.addAttribute("msg", "用户名或密码错误或不存在该管理员");
            return "adminlogin";
        }
    }
}
