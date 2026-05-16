package com.blog.controller;

import com.blog.common.Result;
import com.blog.entity.BlogText;
import com.blog.entity.User;
import com.blog.service.BlogTextService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Controller
@RequestMapping("/index")
public class BlogController {

    private static final int CONTENT_MAX_LEN = 100_000;

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp"
    );

    private static final List<String> ALLOWED_EXTENSIONS = List.of(".jpg", ".jpeg", ".png", ".gif", ".webp");

    @Autowired
    private BlogTextService blogTextService;

    @Value("${blog.text-images.path:D:/XXX/x5/Blog/src/main/resources/static/textavatar/}")
    private String blogTextImageUploadPath;

    @GetMapping
    public String index() {
        return "redirect:/blog/index";
    }

    @GetMapping("/information")
    public String information() {
        return "information";
    }

    @GetMapping("/edit")
    public String edit(@RequestParam(required = false) Long id,
                       HttpSession session,
                       Model model) {
        User user = currentUser(session);
        if (user == null) {
            return "redirect:/blog/login";
        }
        model.addAttribute("user", user);
        if (id != null) {
            BlogText existing = blogTextService.getOwnBlog(id, user.getName());
            if (existing == null) {
                return "redirect:/index/myblog";
            }
            model.addAttribute("editBlogId", existing.getBlogId());
            model.addAttribute("blogTitle", existing.getBlogTitle());
            model.addAttribute("blogTags", existing.getBlogTags());
            model.addAttribute("blogContent", existing.getBlogContent());
            model.addAttribute("blogImages", existing.getBlogImages() == null ? "" : existing.getBlogImages());
        }
        return "edit";
    }

    @GetMapping("/myblog")
    public String myBlog(HttpSession session, Model model) {
        User user = currentUser(session);
        if (user == null) {
            return "redirect:/blog/login";
        }
        model.addAttribute("user", user);
        model.addAttribute("blogList", blogTextService.listByBloggerName(user.getName()));
        return "myBlog";
    }

    @GetMapping("/blog/detail")
    public String blogDetail(@RequestParam("id") Long id,
                             HttpSession session,
                             Model model) {
        User user = currentUser(session);
        if (user == null) {
            return "redirect:/blog/login";
        }
        BlogText blog = blogTextService.getOwnBlog(id, user.getName());
        if (blog == null) {
            return "redirect:/index/myblog";
        }
        model.addAttribute("user", user);
        model.addAttribute("blog", blog);
        model.addAttribute("readOnly", Boolean.FALSE);
        return "blogDetail";
    }

    /**
     * 首页等入口阅读站内任意文章（需登录）；「我的博客」中的编辑/删除仍走 {@link #blogDetail}。
     */
    @GetMapping("/blog/read")
    public String blogRead(@RequestParam("id") Long id,
                           HttpSession session,
                           Model model) {
        User user = currentUser(session);
        if (user == null) {
            return "redirect:/blog/login";
        }
        BlogText blog = blogTextService.getById(id);
        if (blog == null) {
            return "redirect:/blog/index";
        }
        model.addAttribute("user", user);
        model.addAttribute("blog", blog);
        model.addAttribute("readOnly", Boolean.TRUE);
        return "blogDetail";
    }

    @PostMapping("/upload-blog-image")
    @ResponseBody
    public Result<Map<String, String>> uploadBlogImage(HttpSession session,
                                                         @RequestParam("file") MultipartFile file) {
        User user = currentUser(session);
        if (user == null) {
            return Result.error("请先登录");
        }
        if (file == null || file.isEmpty()) {
            return Result.error("请选择图片文件");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            return Result.error("仅支持 JPG、PNG、GIF、WEBP 图片");
        }
        String ext = resolveAllowedExtension(file.getOriginalFilename());
        if (ext == null) {
            return Result.error("不支持的图片扩展名");
        }

        String base = blogTextImageUploadPath == null ? "" : blogTextImageUploadPath.trim();
        if (base.isEmpty()) {
            return Result.error("未配置配图保存目录");
        }
        if (!base.endsWith("/")) {
            base += "/";
        }

        Path dir = Paths.get(base);
        try {
            Files.createDirectories(dir);
            String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
            Path target = dir.resolve(fileName);
            file.transferTo(target);

            Map<String, String> data = Map.of(
                    "url", "/textavatar/" + fileName
            );
            return Result.success(data, "上传成功");
        } catch (IOException e) {
            return Result.error("保存图片失败：" + e.getMessage());
        }
    }

    @PostMapping("/publish")
    public String publish(HttpSession session,
                          @RequestParam String blogTitle,
                          @RequestParam String blogTags,
                          @RequestParam String blogContent,
                          @RequestParam(required = false) String blogImages,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        User user = currentUser(session);
        if (user == null) {
            return "redirect:/blog/login";
        }

        blogTitle = blogTitle == null ? "" : blogTitle.trim();
        blogTags = blogTags == null ? "" : blogTags.trim();
        blogContent = blogContent == null ? "" : blogContent.trim();
        blogImages = blogImages == null ? "" : blogImages.trim();
        if (blogImages.isEmpty()) {
            blogImages = null;
        }

        String err = validateBlogFields(blogTitle, blogTags, blogContent, blogImages);
        if (err != null) {
            model.addAttribute("user", user);
            model.addAttribute("msg", err);
            model.addAttribute("blogTitle", blogTitle);
            model.addAttribute("blogTags", blogTags);
            model.addAttribute("blogContent", blogContent);
            model.addAttribute("blogImages", blogImages == null ? "" : blogImages);
            return "edit";
        }

        BlogText blogText = new BlogText();
        blogText.setBloggerName(user.getName());
        blogText.setBlogTitle(blogTitle);
        blogText.setBlogTags(blogTags);
        blogText.setBlogContent(blogContent);
        blogText.setBlogImages(blogImages);

        if (!blogTextService.publish(blogText)) {
            model.addAttribute("user", user);
            model.addAttribute("msg", "发布失败，请稍后重试");
            model.addAttribute("blogTitle", blogTitle);
            model.addAttribute("blogTags", blogTags);
            model.addAttribute("blogContent", blogContent);
            model.addAttribute("blogImages", blogImages == null ? "" : blogImages);
            return "edit";
        }

        redirectAttributes.addFlashAttribute("msg", "发布成功，已展示在「我的博客」列表中");
        return "redirect:/index/myblog";
    }

    @PostMapping("/update-blog")
    public String updateBlog(HttpSession session,
                             @RequestParam Long blogId,
                             @RequestParam String blogTitle,
                             @RequestParam String blogTags,
                             @RequestParam String blogContent,
                             @RequestParam(required = false) String blogImages,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        User user = currentUser(session);
        if (user == null) {
            return "redirect:/blog/login";
        }

        blogTitle = blogTitle == null ? "" : blogTitle.trim();
        blogTags = blogTags == null ? "" : blogTags.trim();
        blogContent = blogContent == null ? "" : blogContent.trim();
        blogImages = blogImages == null ? "" : blogImages.trim();
        if (blogImages.isEmpty()) {
            blogImages = null;
        }

        String err = validateBlogFields(blogTitle, blogTags, blogContent, blogImages);
        if (err != null) {
            model.addAttribute("user", user);
            model.addAttribute("msg", err);
            model.addAttribute("editBlogId", blogId);
            model.addAttribute("blogTitle", blogTitle);
            model.addAttribute("blogTags", blogTags);
            model.addAttribute("blogContent", blogContent);
            model.addAttribute("blogImages", blogImages == null ? "" : blogImages);
            return "edit";
        }

        BlogText blogText = new BlogText();
        blogText.setBlogId(blogId);
        blogText.setBloggerName(user.getName());
        blogText.setBlogTitle(blogTitle);
        blogText.setBlogTags(blogTags);
        blogText.setBlogContent(blogContent);
        blogText.setBlogImages(blogImages);

        if (!blogTextService.updateOwnBlog(blogText, user.getName())) {
            model.addAttribute("user", user);
            model.addAttribute("msg", "保存失败：文章不存在或无权修改");
            model.addAttribute("editBlogId", blogId);
            model.addAttribute("blogTitle", blogTitle);
            model.addAttribute("blogTags", blogTags);
            model.addAttribute("blogContent", blogContent);
            model.addAttribute("blogImages", blogImages == null ? "" : blogImages);
            return "edit";
        }

        redirectAttributes.addFlashAttribute("msg", "修改已保存");
        return "redirect:/index/myblog";
    }

    @PostMapping("/delete-blog")
    public String deleteBlog(@RequestParam("id") Long id,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        User user = currentUser(session);
        if (user == null) {
            return "redirect:/blog/login";
        }
        if (blogTextService.deleteOwnBlog(id, user.getName())) {
            redirectAttributes.addFlashAttribute("msg", "已删除该文章");
        } else {
            redirectAttributes.addFlashAttribute("errMsg", "删除失败：文章不存在或无权操作");
        }
        return "redirect:/index/myblog";
    }

    @GetMapping("/resetpass")
    public String resetPassword() {
        return "resetpass";
    }

    @GetMapping("/user/profile")
    public String userProfile(@RequestParam("name") String name,
                              HttpSession session,
                              Model model) {
        User currentUser = currentUser(session);
        if (currentUser == null) {
            return "redirect:/blog/login";
        }
        User profileUser = blogTextService.getUserByName(name);
        if (profileUser == null) {
            return "redirect:/blog/index";
        }
        model.addAttribute("user", currentUser);
        model.addAttribute("profileUser", profileUser);
        model.addAttribute("blogList", blogTextService.listByBloggerName(name));
        return "userProfile";
    }


    @PostMapping("/information")
    public String informationPost(HttpSession session, Model model) {
        Object user = session.getAttribute("user");
        if (user == null) {
            return "redirect:/blog/login";
        }
        model.addAttribute("user", user);

        return "information";
    }

    private static User currentUser(HttpSession session) {
        Object u = session.getAttribute("user");
        return u instanceof User ? (User) u : null;
    }

    private static String validateBlogFields(String blogTitle, String blogTags, String blogContent, String blogImages) {
        if (blogTitle.isEmpty()) {
            return "请填写标题";
        }
        if (blogTitle.length() > 200) {
            return "标题不能超过 200 字";
        }
        if (blogTags.isEmpty()) {
            return "请填写标签（多个用英文逗号分隔）";
        }
        if (blogTags.length() > 300) {
            return "标签总长不能超过 300 字符";
        }
        if (blogContent.isEmpty() || blogContent.length() > CONTENT_MAX_LEN) {
            return "正文不能为空且不能超过 " + CONTENT_MAX_LEN + " 字";
        }
        if (blogImages != null && blogImages.length() > 1000) {
            return "配图地址总长不能超过 1000 字符（请减少图片数量）";
        }
        return null;
    }

    private static String resolveAllowedExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return null;
        }
        String raw = originalFilename.substring(originalFilename.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        return ALLOWED_EXTENSIONS.contains(raw) ? raw : null;
    }
}
