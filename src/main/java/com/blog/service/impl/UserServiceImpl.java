package com.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.blog.entity.User;
import com.blog.mapper.UserMapper;
import com.blog.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
import java.util.UUID;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper,User> implements UserService {

    // 头像上传路径（从配置文件读取，也可直接写死）
    @Value("${avatar.upload.path:D:/XXX/x5/Blog/src/main/resources/static/images/}")
    private String avatarUploadPath;

    @Autowired
    private UserMapper userMapper;

    @Override
    public List<User> findAll() { return  userMapper.findAll(); }

    @Override
    public List<User> selectMan() {
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper
                .select("id","name","sex")
                .eq("sex","男");
        List<User> users = userMapper.selectList(queryWrapper);
        return users;
    }


//    //用户注册
//    @Override
//    public boolean register(User user) {
//        //1.查询用户名是否存在
//        User existuser=baseMapper.selectByUsername(user.getName());
//        if (existuser!=null){
//            return false;//用户名存在，注册失败
//        }
//        //反之
//        return save(user);
//    }
//
//    //用户登录
//    @Override
//    public User login(String username, String password) {
//        // 1. 根据用户名查询用户
//        User user = baseMapper.selectByUsername(username);
//        if (user == null) {
//            // 用户名不存在
//            return null;
//        }
//        // 2. 校验密码（简单匹配，无加密）
//        if (password.equals(user.getPwd())) {
//            // 密码正确，返回用户信息
//            return user;
//        }
//        // 密码错误
//        return null;
//    }


    @Override
    public Integer register(User user) {
        // 1. 检查用户名是否已存在
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getName, user.getName());
        User existUser = baseMapper.selectOne(queryWrapper);
        if (existUser != null) {
            return 0; // 用户名已存在，注册失败
        }
        //检查邮箱是否存在
        queryWrapper.clear();
        queryWrapper.eq(User::getEmail, user.getEmail());
        User existUser1 = baseMapper.selectOne(queryWrapper);
        if (existUser1 != null) {
            return 1;
        }
        //检查电话号码
        queryWrapper.clear();
        queryWrapper.eq(User::getPhone, user.getPhone());
        User existUser2 = baseMapper.selectOne(queryWrapper);
        if (existUser2 != null) {
            return 2;
        }

        // 生成唯一的account_id
        String accountId = generateAccountId();
        user.setAccountId(accountId);

        // 2. 密码加密（MD5，实际项目建议用BCrypt）
        String encryptPwd = DigestUtils.md5DigestAsHex(user.getPwd().getBytes());
        user.setPwd(encryptPwd);

        // 3. 设置默认值（可选）
        if (user.getRole() == null) {
            user.setRole(0); // 0=普通用户，1=管理员
        }

        // 4. 插入数据库
        int insertResult = baseMapper.insert(user);
        if (insertResult > 0) {
            return 3; // 注册成功，返回3（你可以自定义这个值）
        } else {
            return -1; // 插入数据库失败（比如数据库异常）
        }
    }

    /**
     * 生成唯一的account_id（8位随机字符串）
     */
    private String generateAccountId() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder();
        java.util.Random random = new java.util.Random();
        String accountId;
        boolean isUnique = false;
        
        // 生成直到找到唯一的account_id
        do {
            sb.setLength(0);
            for (int i = 0; i < 8; i++) {
                sb.append(chars.charAt(random.nextInt(chars.length())));
            }
            accountId = sb.toString();
            
            // 检查是否已存在
            LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(User::getAccountId, accountId);
            User existing = baseMapper.selectOne(queryWrapper);
            isUnique = (existing == null);
        } while (!isUnique);
        
        return accountId;
    }

    @Override
    public User login(String username, String password) {
        // 1. 根据用户名查询用户
        User user = baseMapper.selectByUsername(username);
        if (user == null) {
            return null; // 用户名不存在
        }

        // 2. 验证密码（MD5加密后对比）
        String encryptPwd = DigestUtils.md5DigestAsHex(password.getBytes());
        if (!encryptPwd.equals(user.getPwd())) {
            return null; // 密码错误
        }

        return user; // 登录成功
    }


    //管理员登录
    @Override
    public User adminlogin(String username, String password) {
        // 1. 根据用户名查询用户
        User user = baseMapper.selectByUsername(username);
        if (user == null) {
            // 用户名不存在
            return null;
        }

        //身份判断
        if (baseMapper.selectRoleByName(username) != 1) {

            return null;
        }
        // 2. 校验密码与身份（简单匹配，无加密）
        if (password.equals(user.getPwd())) {
            // 密码正确，返回用户信息
            return user;
        }
        // 密码错误
        return null;
    }



    //普通用户修改个人信息
    @Override
    @Transactional
    public boolean updateInfo(User user) {
        return lambdaUpdate()
                .eq(User::getId,user.getId())
                .set(user.getAccountId()!=null,User::getAccountId,user.getAccountId())
                .set(user.getName()!=null,User::getName,user.getName())
                .set(user.getSex() != null, User::getSex, user.getSex())
                .set(user.getPhone() != null, User::getPhone, user.getPhone())
                .set(user.getEmail() != null, User::getEmail, user.getEmail())
                .set(user.getAddress() != null, User::getAddress, user.getAddress())
                .set(user.getHobby() != null, User::getHobby, user.getHobby())
                .update();
    }


    //修改头像
    // 新增：实现头像更新逻辑
    @Override
    @Transactional
    public String updateAvatar(Long userId, MultipartFile file) throws Exception {
        // 1. 校验文件是否为空
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传的头像文件不能为空");
        }

        // 2. 校验文件类型（仅允许图片）
        String originalFilename = file.getOriginalFilename();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        if (!suffix.matches("\\.(jpg|jpeg|png|gif)$")) {
            throw new IllegalArgumentException("仅支持jpg、jpeg、png、gif格式的图片");
        }

        // 3. 生成唯一文件名（避免重复）
        String newFileName = UUID.randomUUID().toString() + suffix;
        String filePath = avatarUploadPath + newFileName;

        // 4. 创建目录（如果不存在）
        File destFile = new File(filePath);
        if (!destFile.getParentFile().exists()) {
            destFile.getParentFile().mkdirs();
        }

        // 5. 保存文件到指定目录
        file.transferTo(destFile);

        // 6. 更新数据库中的images字段（路径格式：/images/文件名）
        String imagePath = "/images/" + newFileName;
        lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getImages, imagePath)
                .update();

        // 7. 返回新的头像路径
        return imagePath;
    }

    @Override
    public List<User> getUsersWithBlogCount() {
        return userMapper.selectUsersWithBlogCount();
    }
}
