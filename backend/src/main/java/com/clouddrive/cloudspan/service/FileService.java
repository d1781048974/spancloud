package com.clouddrive.cloudspan.service;

import com.clouddrive.cloudspan.entity.FileEntity;
import java.util.List;
import java.util.Map;

/**
 * 文件服务接口
 *
 * 这是云盘系统最核心的服务，管理所有文件和文件夹的增删改查
 *
 * 模块划分：
 *   文件管理：listFiles / createFolder / rename / deleteToRecycle
 *   上传下载：uploadFile / downloadFile
 *   预览功能：previewFile / getFileById
 *   回收站：  listRecycle / restore / permanentDelete / clearRecycle
 *
 * 权限控制：所有方法都要求传入 userId，在 Service 层校验
 *   "这个文件是你的，才能操作" — 不依赖 Controller 层校验
 */
public interface FileService {

    // ==================== 文件管理 ====================

    /**
     * 查询指定文件夹下的内容
     * @param userId   当前用户ID（只能看自己的文件）
     * @param parentId 父文件夹ID，null 表示根目录
     * @return 文件和文件夹列表（文件夹排前面，按名称排序）
     */
    List<FileEntity> listFiles(Long userId, Long parentId);

    /**
     * 新建文件夹
     * @return 创建成功返回文件夹实体，同名返回 null
     */
    FileEntity createFolder(Long userId, Long parentId, String folderName);

    /**
     * 重命名文件或文件夹
     * @return true=成功，false=文件不存在或不是你的
     */
    boolean rename(Long fileId, Long userId, String newName);

    /**
     * 删除（移到回收站，不是真删）
     * 只改 is_deleted=1 和 deleted_at=当前时间
     * @return true=成功，false=文件不存在或不是你的
     */
    boolean deleteToRecycle(Long fileId, Long userId);

    /** 根据主键ID查询文件 */
    FileEntity getById(Long fileId);

    /**
     * 根据ID查询文件（带权限校验）
     * @return 文件实体，不存在/不是你的/在回收站 → 返回 null
     */
    FileEntity getFileById(Long fileId, Long userId);

    // ==================== 上传下载 ====================

    /**
     * 上传文件
     * 包含：MD5计算 → 秒传检测 → 物理存储 → 数据库记录
     * @param storageDir 存储目录（当前未使用，由 StorageService 决定路径）
     */
    FileEntity uploadFile(Long userId, Long parentId, String originalName,
                          byte[] data, String storageDir) throws Exception;

    /**
     * 下载文件
     * 权限校验后，从 StorageService 读取文件字节返回
     */
    byte[] downloadFile(Long fileId, Long userId) throws Exception;

    // ==================== 文件预览 ====================

    /**
     * 获取文件预览信息
     * 根据文件类型返回不同的预览策略：
     *   文本 → 返回文本内容
     *   图片 → 返回流地址 /api/file/{id}/stream
     *   视频/音频 → 返回流地址
     *   其他 → 提示"暂不支持预览"
     *
     * @return Map 包含 previewType / url / content 等字段
     */
    Map<String, Object> previewFile(Long fileId, Long userId) throws Exception;

    // ==================== 回收站 ====================

    /**
     * 回收站列表
     * 只查 is_deleted=1 的文件，按删除时间倒序
     */
    List<FileEntity> listRecycle(Long userId);

    /**
     * 恢复文件（从回收站还原）
     * 改 is_deleted=0，清空 deleted_at
     */
    boolean restore(Long fileId, Long userId);

    /**
     * 永久删除
     * 物理删除：删磁盘文件 + 删数据库记录
     * 注意：文件夹只删记录不删磁盘（文件夹本身不占空间）
     */
    boolean permanentDelete(Long fileId, Long userId);

    /**
     * 清空回收站
     * 批量永久删除当前用户回收站里的所有文件
     */
    boolean clearRecycle(Long userId);
}
