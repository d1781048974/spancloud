package com.clouddrive.cloudspan.controller;

import com.clouddrive.cloudspan.common.Result;
import com.clouddrive.cloudspan.entity.User;
import com.clouddrive.cloudspan.service.UserService;
import com.clouddrive.cloudspan.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private final UserService userService;
    @Autowired
    private final JwtUtil jwtUtil;

    public UserController(UserService userService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 注册
     * POST /api/user/register
     * Body: { "username": "xxx", "password": "xxx", "email": "xxx" }
     */
    @PostMapping("/register")
    public Result<?> register(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        String email = body.get("email");

        // 参数校验
        if (username == null || username.isBlank()) {
            return Result.fail(400, "用户名不能为空");
        }
        if (password == null || password.length() < 6) {
            return Result.fail(400, "密码至少6位");
        }

        User user = userService.register(username, password, email);
        if (user == null) {
            return Result.fail(409, "用户名已存在");
        }
        return Result.ok("注册成功");
    }

    /**
     * 登录
     * POST /api/user/login
     * Body: { "username": "xxx", "password": "xxx" }
     */
    @PostMapping("/login")
    public Result<?> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");

        // 1. 查用户
        User user = userService.findByUsername(username);
        if (user == null) {
            return Result.fail(401, "用户名或密码错误");
        }

        // 2. 检查状态
        if (user.getStatus() == 0) {
            return Result.fail(403, "账号已被禁用");
        }

        // 3. 验证密码（这里需要改 UserService，暴露密码比对方法）
        // 暂时先跳过，后面补充
        if (!userService.checkPassword(password, user.getPassword())) {
            return Result.fail(401, "用户名或密码错误");
        }

        // 4. 生成 JWT
        String token = jwtUtil.generateToken(user.getId(), user.getUsername());

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userId", user.getId());
        data.put("username", user.getUsername());
        data.put("totalSpace", user.getTotalSpace());
        data.put("usedSpace", user.getUsedSpace());

        return Result.ok(data);
    }

    /**
     * 获取当前用户信息
     * GET /api/user/info
     * Header: Authorization: Bearer <token>
     */
    @GetMapping("/info")
    public Result<?> getUserInfo(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null) {
            return Result.fail(401, "未登录");
        }

        User user = userService.getById(userId);
        if (user == null) {
            return Result.fail(404, "用户不存在");
        }

        // 不返回密码
        user.setPassword(null);
        return Result.ok(user);
    }
}