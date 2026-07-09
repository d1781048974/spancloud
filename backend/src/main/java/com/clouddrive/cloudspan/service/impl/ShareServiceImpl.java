package com.clouddrive.cloudspan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.clouddrive.cloudspan.entity.FileEntity;
import com.clouddrive.cloudspan.entity.Share;
import com.clouddrive.cloudspan.mapper.ShareMapper;
import com.clouddrive.cloudspan.service.ShareService;
import com.clouddrive.cloudspan.service.StorageService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * 分享服务实现
 *
 * 核心设计思想：
 *   分享是"文件的外链"，而不是"文件的拷贝"
 *   用户B通过分享下载文件，实际是从用户A的文件中读取
 *   这样做的好处：不重复占用磁盘空间
 */
@Service
public class ShareServiceImpl extends ServiceImpl<ShareMapper, Share> implements ShareService {

    private final FileServiceImpl fileService;
    private final StorageService storageService;

    public ShareServiceImpl(FileServiceImpl fileService, StorageService storageService) {
        this.fileService = fileService;
        this.storageService = storageService;
    }

    /**
     * 创建分享
     *
     * 流程：
     *   1. 校验：文件存在 + 是你的文件 → 否则返回 null
     *   2. 生成 8 位随机分享码（Base62，218万亿种组合）
     *   3. 设置提取码（可选）、过期时间（可选）
     *   4. 保存分享记录
     *
     * @param userId     分享人ID
     * @param fileId     文件/文件夹ID
     * @param password   提取码（null=无密码）
     * @param expireDays 过期天数（null/0=永久）
     * @return 分享记录，文件不存在或无权分享返回 null
     */
    @Override
    public Share createShare(Long userId, Long fileId, String password, Integer expireDays) {
        // ===== 第1步：权限校验 =====
        // 只有文件的主人才能分享
        FileEntity file = fileService.getById(fileId);
        if (file == null || !file.getUserId().equals(userId)) {
            return null;  // 文件不存在，或不是你的
        }

        // ===== 第2步：创建分享记录 =====
        Share share = new Share();
        share.setUserId(userId);
        share.setFileId(fileId);
        share.setShareCode(generateCode());      // 生成 8 位随机码
        share.setSharePassword(password);         // 提取码（可以为 null）

        // ===== 第3步：设置过期时间 =====
        // expireDays = null 或 0 → 永久有效（expireTime 为 NULL）
        // expireDays = 7    → 7天后过期
        if (expireDays != null && expireDays > 0) {
            share.setExpireTime(LocalDateTime.now().plusDays(expireDays));
        }

        // 初始值
        share.setViewCount(0);
        share.setDownloadCount(0);
        share.setStatus(1);  // 1=正常

        // save() → INSERT INTO share (...)
        this.save(share);
        return share;
    }

    /**
     * 根据分享码查询分享
     *
     * 校验逻辑：
     *   1. share_code 匹配
     *   2. status = 1（未被取消）
     *   3. expire_time > 当前时间（未过期）或 expire_time IS NULL（永久）
     *
     * 以上任一条件不满足 → 返回 null
     */
    @Override
    public Share getByCode(String code) {
        // 查询条件：分享码匹配 + 状态正常
        LambdaQueryWrapper<Share> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Share::getShareCode, code)   // WHERE share_code = ?
                .eq(Share::getStatus, 1);       // AND status = 1

        Share share = this.getOne(wrapper);
        if (share == null) return null;  // 不存在或已取消

        // ===== 额外校验：是否过期 =====
        // 这个校验没法用 SQL 表达（需要和当前时间比较），所以在 Java 中判断
        if (share.getExpireTime() != null
                && share.getExpireTime().isBefore(LocalDateTime.now())) {
            // 到期时间 < 当前时间 → 已过期
            return null;
        }
        return share;
    }

    /**
     * 验证提取码
     *
     * 逻辑：
     *   - 分享不存在 → false
     *   - 分享无密码（sharePassword 为 null 或空）→ 直接 true
     *   - 分享有密码 → 比对输入密码和存储密码是否一致
     */
    @Override
    public boolean verifyPassword(String code, String password) {
        Share share = getByCode(code);
        if (share == null) return false;

        // 无密码分享：任何人直接通过
        if (share.getSharePassword() == null || share.getSharePassword().isEmpty()) {
            return true;
        }

        // 有密码分享：比对提取码
        return share.getSharePassword().equals(password);
    }

    /**
     * 通过分享下载文件
     *
     * 完整安全校验链（5 层）：
     *   ① 分享存在 + 状态正常 + 未过期     → getByCode()
     *   ② 提取码正确                        → verifyPassword()
     *   ③ 文件存在 + 未被删除               → file.getIsDeleted() == 1
     *   ④ 不是文件夹（文件夹不能直接下载）    → file.getIsDir() == 1
     *   ⑤ 文件属于该分享                    → file.getId().equals(share.getFileId())
     *
     * 全部通过后，下载计数 +1，从存储服务读取文件返回
     */
    @Override
    public byte[] downloadSharedFile(String code, Long fileId, String password) throws Exception {
        // ① 验证分享存在且有效
        Share share = getByCode(code);
        if (share == null) throw new IllegalArgumentException("分享不存在或已过期");

        // ② 验证提取码
        if (!verifyPassword(code, password)) {
            throw new IllegalArgumentException("提取码错误");
        }

        // ③④⑤ 验证文件
        FileEntity file = fileService.getById(fileId);
        if (file == null || !file.getId().equals(share.getFileId()) || file.getIsDeleted() == 1) {
            throw new IllegalArgumentException("文件不存在");
        }
        if (file.getIsDir() == 1) {
            throw new IllegalArgumentException("文件夹请逐个下载");
        }

        // 下载计数 +1
        share.setDownloadCount(share.getDownloadCount() + 1);
        this.updateById(share);

        // 从存储服务读取文件内容
        // 注意：这里读的是分享人存储的文件，不是拷贝
        return storageService.download(file.getStoragePath());
    }

    /**
     * 查询我的分享列表
     * 只返回状态正常的，按创建时间倒序（最新的在前面）
     */
    @Override
    public List<Share> myShares(Long userId) {
        LambdaQueryWrapper<Share> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Share::getUserId, userId)     // WHERE user_id = ?
                .eq(Share::getStatus, 1)          // AND status = 1（正常）
                .orderByDesc(Share::getCreatedAt); // ORDER BY created_at DESC
        return this.list(wrapper);
    }

    /**
     * 取消分享
     * 逻辑删除：只改 status 字段为 0，不删数据库记录
     * 权限校验：只能取消你自己的分享
     */
    @Override
    public boolean cancelShare(Long shareId, Long userId) {
        Share share = this.getById(shareId);
        if (share == null || !share.getUserId().equals(userId)) {
            return false;  // 分享不存在，或不是你的
        }
        share.setStatus(0);  // 标记为已取消
        return this.updateById(share);
    }

    /**
     * 生成 8 位随机分享码
     *
     * 字符集：Base62 = A-Z(26) + a-z(26) + 0-9(10) = 62 个字符
     * 组合数：62^8 ≈ 218,340,105,584,896 ≈ 218 万亿
     *
     * 安全性分析：
     *   - 即使每秒尝试 100 万次，穷举全部也需要约 7 年
     *   - 分享码不是用来防暴力破解的（有提取码做保护）
     *   - 它的作用是：不能被别人猜到（random），方便分享（短）
     */
    private String generateCode() {
        // Base62 字符集：去掉容易混淆的字符（如 0/O、1/l/I）
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        Random random = new Random();
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
