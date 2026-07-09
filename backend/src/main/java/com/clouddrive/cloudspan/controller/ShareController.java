package com.clouddrive.cloudspan.controller;

import com.clouddrive.cloudspan.common.Result;
import com.clouddrive.cloudspan.entity.Share;
import com.clouddrive.cloudspan.service.ShareService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 分享控制器
 *
 * 分享功能对外暴露 5 个接口：
 *
 *   需要登录（带 Authorization Header）：
 *     POST   /api/share           → 创建分享
 *     GET    /api/share/my         → 我的分享列表
 *     DELETE /api/share/{id}       → 取消分享
 *
 *   不需要登录（公开访问）：
 *     GET    /api/share/{code}              → 查看分享内容（需提取码）
 *     GET    /api/share/{code}/download/{id} → 下载分享的文件（需提取码）
 *
 * 安全要点：
 *   - 所有返回结果中，提取码（sharePassword）必须清空，不能暴露给前端
 *   - 公开接口不需要 JWT，但需要分享码 + 提取码双重验证
 */
@RestController
@RequestMapping("/api/share")
public class ShareController {

    private final ShareService shareService;

    public ShareController(ShareService shareService) {
        this.shareService = shareService;
    }

    /**
     * 创建分享（需要登录）
     *
     * 请求示例：
     *   POST /api/share
     *   Header: Authorization: Bearer <token>
     *   Body: {
     *     "fileId": 3,           // 必填：要分享的文件ID
     *     "password": "1234",    // 可选：提取码，不填=无密码分享
     *     "expireDays": 7        // 可选：过期天数，不填=永久有效
     *   }
     *
     * 注意：返回的 sharePassword 被清空（安全考虑）
     */
    @PostMapping
    public Result<?> createShare(HttpServletRequest request,
                                 @RequestBody Map<String, Object> body) {
        // 从 JWT 过滤器注入的 userId 获取当前用户
        Long userId = (Long) request.getAttribute("userId");

        // 解析请求参数（Map<String, Object> 允许字段可选）
        Long fileId = Long.valueOf(body.get("fileId").toString());
        String password = (String) body.get("password");       // 可为 null
        Integer expireDays = body.get("expireDays") != null
                ? Integer.valueOf(body.get("expireDays").toString()) : null;

        Share share = shareService.createShare(userId, fileId, password, expireDays);
        if (share == null) {
            return Result.fail(403, "文件不存在或无权分享");
        }

        // 安全：清空提取码，不让前端看到
        share.setSharePassword(null);
        return Result.ok(share);
    }

    /**
     * 查看分享内容（公开接口，不需要登录）
     *
     * 请求示例：
     *   GET /api/share/aBcDeFgH?password=1234
     *
     * 流程：
     *   1. 验证提取码（如果有设置的话）
     *   2. 查分享记录（自动检查过期和状态）
     *   3. 返回分享信息（不含提取码）
     *
     * 注意：即使没有提取码，也应该传 password 参数
     *       有提取码 → 必须正确
     *       无提取码 → password 参数不起作用
     */
    @GetMapping("/{code}")
    public Result<?> viewShare(@PathVariable String code,
                               @RequestParam(required = false) String password) {
        // 第1步：验证提取码
        if (!shareService.verifyPassword(code, password)) {
            return Result.fail(403, "提取码错误");
        }

        // 第2步：查分享记录
        Share share = shareService.getByCode(code);
        if (share == null) {
            return Result.fail(404, "分享不存在或已过期");
        }

        // 安全：不暴露提取码
        share.setSharePassword(null);
        return Result.ok(share);
    }

    /**
     * 下载分享的文件（公开接口，不需要登录）
     *
     * 请求示例：
     *   GET /api/share/aBcDeFgH/download/3?password=1234
     *
     * 响应：文件的二进制流，浏览器自动触发下载
     *
     * 注意：这个接口返回的是原始文件流，不是 JSON
     *       因为下游消费者可能是浏览器、wget、下载工具等
     */
    @GetMapping("/{code}/download/{fileId}")
    public void downloadShared(@PathVariable String code,
                               @PathVariable Long fileId,
                               @RequestParam(required = false) String password,
                               HttpServletResponse response) {
        try {
            // 从分享服务获取文件字节（内部做全部校验）
            byte[] data = shareService.downloadSharedFile(code, fileId, password);

            // 设置响应头，让浏览器以"下载"方式处理
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=\"download\"");
            response.getOutputStream().write(data);
            response.getOutputStream().flush();

        } catch (IllegalArgumentException e) {
            response.setStatus(403);  // 权限不足（提取码错、过期等）
        } catch (Exception e) {
            response.setStatus(500);  // 服务器内部错误
        }
    }

    /**
     * 我的分享列表（需要登录）
     *
     * 请求示例：
     *   GET /api/share/my
     *   Header: Authorization: Bearer <token>
     *
     * 返回当前用户创建的所有有效分享
     */
    @GetMapping("/my")
    public Result<?> myShares(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        List<Share> shares = shareService.myShares(userId);

        // 安全：逐个清空提取码
        shares.forEach(s -> s.setSharePassword(null));
        return Result.ok(shares);
    }

    /**
     * 取消分享（需要登录）
     *
     * 请求示例：
     *   DELETE /api/share/5
     *   Header: Authorization: Bearer <token>
     *
     * 取消后分享链接立即失效，但不会删除已产生的分享记录
     */
    @DeleteMapping("/{id}")
    public Result<?> cancelShare(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute("userId");
        boolean ok = shareService.cancelShare(id, userId);
        return ok ? Result.ok("已取消分享") : Result.fail(403, "操作失败");
    }
}
