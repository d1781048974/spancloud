package com.clouddrive.cloudspan.service;

import com.clouddrive.cloudspan.entity.Share;
import java.util.List;

/**
 * 分享服务接口
 *
 * 业务流程：
 *   ┌─────────┐    创建分享      ┌─────────┐
 *   │ 用户A   │ ───────────────→ │  Share   │
 *   │（分享人）│ ← 返回分享码     │  记录    │
 *   └─────────┘                 └────┬────┘
 *                                    │ 包含: 分享码+提取码+过期时间
 *                                    ↓
 *                              ┌─────────┐
 *                              │ 用户B   │
 *                              │（接收人）│
 *                              │ 凭分享码查看
 *                              │ 凭提取码下载
 *                              └─────────┘
 *
 * 安全性：
 *   - 查看和下载都不需要登录（公开访问）
 *   - 但有提取码保护 + 过期时间限制
 */
public interface ShareService {

    /**
     * 创建分享
     * @param userId     分享人ID
     * @param fileId     要分享的文件/文件夹ID
     * @param password   提取码（null=无密码）
     * @param expireDays 过期天数（null=永久）
     * @return 创建好的分享记录（含分享码）
     */
    Share createShare(Long userId, Long fileId, String password, Integer expireDays);

    /**
     * 通过分享码查找分享
     * 会自动检查：状态是否正常、是否过期
     * @param code 8位分享码
     * @return 分享记录，过期或已取消返回 null
     */
    Share getByCode(String code);

    /**
     * 验证提取码
     * 如果分享无密码 → 直接返回 true
     * 如果分享有密码 → 比对用户输入的密码
     * @param code     分享码
     * @param password 用户输入的提取码
     * @return true=验证通过，false=密码错误或分享不存在
     */
    boolean verifyPassword(String code, String password);

    /**
     * 通过分享下载文件
     * 完整校验链：分享存在 → 状态正常 → 未过期 → 提取码正确 → 文件存在
     * @param code     分享码
     * @param fileId   要下载的文件ID
     * @param password 提取码
     * @return 文件字节数组
     */
    byte[] downloadSharedFile(String code, Long fileId, String password) throws Exception;

    /**
     * 我的分享列表
     * 只返回状态正常的分享（已取消的不显示）
     */
    List<Share> myShares(Long userId);

    /**
     * 取消分享（逻辑删除，设 status=0）
     * 只能取消自己的分享
     */
    boolean cancelShare(Long shareId, Long userId);
}
