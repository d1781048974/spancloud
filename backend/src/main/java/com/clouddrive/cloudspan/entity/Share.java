package com.clouddrive.cloudspan.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 分享实体类，对应数据库 share 表
 *
 * 分享功能的核心数据模型：
 *   用户A 分享文件给 用户B
 *   用户A 创建一条分享记录 → 生成一个 8 位分享码 → 用户B 凭分享码查看/下载
 *
 * 安全机制：
 *   1. 提取码（optional）：4-6位数字，防止链接被陌生人随意访问
 *   2. 过期时间（optional）：1天/7天/30天/永久
 *   3. 分享可随时取消（status=0）
 */
@Data
@TableName("share")
public class Share {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 分享人ID（谁创建的分享） */
    private Long userId;

    /** 被分享的文件/文件夹ID（来自 file 表） */
    private Long fileId;

    /**
     * 8 位随机分享码，唯一且不可猜测
     * 由 Base62 字符集生成：A-Z a-z 0-9（共62个字符）
     * 8位组合 = 62^8 ≈ 218万亿种可能，暴力穷举几乎不可能
     */
    private String shareCode;

    /**
     * 提取码，4-6位数字
     * null 或空字符串 = 无提取码，任何人拿到链接就能看
     * 有值 = 需要输入正确提取码才能查看/下载
     */
    private String sharePassword;

    /**
     * 过期时间
     * NULL = 永久有效
     * 有值 = 超过这个时间后接口返回"分享已过期"
     */
    private LocalDateTime expireTime;

    /** 浏览次数（每次打开分享链接 +1） */
    private Integer viewCount;

    /** 下载次数（每次下载分享文件 +1） */
    private Integer downloadCount;

    /**
     * 分享状态
     * 1 = 正常（分享链接可用）
     * 0 = 已取消（分享链接失效）
     */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
