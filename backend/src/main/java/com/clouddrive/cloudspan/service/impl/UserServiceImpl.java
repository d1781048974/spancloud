package com.clouddrive.cloudspan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.clouddrive.cloudspan.entity.User;
import com.clouddrive.cloudspan.mapper.UserMapper;
import com.clouddrive.cloudspan.service.UserService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public User register(String username, String password, String email) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username); //从User中提取username
        if (this.getOne(wrapper) != null) {
            return null;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password)); //加密
        user.setEmail(email);
        user.setTotalSpace(1024L * 1024 * 1024);
        user.setUsedSpace(0L);
        user.setRole("USER");
        user.setStatus(1);
        this.save(user); //保存用户
        return user;
    }

    @Override
    public User findByUsername(String username) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        return this.getOne(wrapper);
    }

    @Override
    public boolean checkPassword(String rawPassword, String encodedPassword) {
        return passwordEncoder.matches(rawPassword, encodedPassword);
    } //BCryptPasswordEncoder.matches() 把明文和密文比对，因为 BCrypt 每次加密盐不一样，不能直接比字符串。

    @Override
    public User getById(Long id) {
        return super.getById(id);
    }

}