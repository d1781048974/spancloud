package com.clouddrive.cloudspan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.clouddrive.cloudspan.entity.FileEntity;
import com.clouddrive.cloudspan.mapper.FileMapper;
import com.clouddrive.cloudspan.service.FileService;
import com.clouddrive.cloudspan.service.StorageService;
import com.clouddrive.cloudspan.util.FileUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 文件服务实现类
 *
 * 继承 ServiceImpl<FileMapper, FileEntity>：
 *   获得 MyBatis-Plus 内置的 save/update/delete/getById/list 等方法
 *
 * 实现 FileService 接口：
 *   提供自定义的文件业务逻辑
 */
@Service
public class FileServiceImpl extends ServiceImpl<FileMapper, FileEntity> implements FileService {

    /** 存储服务（可能是本地/MinIO/OSS，由配置文件决定） */
    private final StorageService storageService;

    /** 构造器注入：Spring 会自动传入 StorageService 的实现类实例 */
    public FileServiceImpl(StorageService storageService) {
        this.storageService = storageService;
    }

    /**
     * 查询文件列表
     *
     * 查询条件：
     *   1. 只查当前用户的文件
     *   2. 只查未删除的文件（回收站的不显示）
     *   3. 查指定父文件夹下的内容（parentId=null 表示根目录）
     *
     * 排序规则：文件夹排前面 → 按文件名升序
     *
     * @param userId   当前用户ID
     * @param parentId 父文件夹ID，null 表示根目录
     * @return 文件列表（包含文件和文件夹）
     */
    @Override
    public List<FileEntity> listFiles(Long userId, Long parentId) {
        // LambdaQueryWrapper：用 Lambda 表达式构建 SQL 条件，避免字符串硬编码
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();

        // 条件1：只查当前用户的
        wrapper.eq(FileEntity::getUserId, userId)
                // 条件2：只查未删除的（is_deleted = 0）
                .eq(FileEntity::getIsDeleted, 0);

        // 条件3：指定父文件夹
        if (parentId == null) {
            // parentId 为 null → 查根目录（parent_id IS NULL）
            wrapper.isNull(FileEntity::getParentId);
        } else {
            // parentId 有值 → 查该文件夹下的内容（parent_id = ?）
            wrapper.eq(FileEntity::getParentId, parentId);
        }

        // 排序：is_dir 降序（文件夹=1 排在文件=0 前面），再按文件名升序
        wrapper.orderByDesc(FileEntity::getIsDir)
                .orderByAsc(FileEntity::getFileName);

        // list() 是 ServiceImpl 提供的方法，等价于 SELECT *
        return this.list(wrapper);
    }

    /**
     * 新建文件夹
     *
     * 流程：
     *   1. 检查当前目录下是否有同名文件夹
     *   2. 有 → 返回 null（由 Controller 返回 409 冲突）
     *   3. 没有 → 创建文件夹记录，保存到数据库
     *
     * @return 创建成功的文件夹实体，同名时返回 null
     */
    @Override
    public FileEntity createFolder(Long userId, Long parentId, String folderName) {
        // ===== 第1步：检查同名 =====
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileEntity::getUserId, userId)       // 当前用户
                .eq(FileEntity::getFileName, folderName) // 同名
                .eq(FileEntity::getIsDir, 1)             // 是文件夹
                .eq(FileEntity::getIsDeleted, 0);        // 未被删除

        if (parentId == null) {
            wrapper.isNull(FileEntity::getParentId);     // 根目录下的
        } else {
            wrapper.eq(FileEntity::getParentId, parentId); // 指定目录下的
        }

        // count() 统计符合条件的记录数，>0 说明已有同名文件夹
        if (this.count(wrapper) > 0) {
            return null;  // 同名 → 返回 null，Controller 返回 409
        }

        // ===== 第2步：创建文件夹 =====
        FileEntity folder = new FileEntity();
        folder.setUserId(userId);
        folder.setParentId(parentId);
        folder.setFileName(folderName);
        folder.setFileType(0);        // 文件夹类型=0
        folder.setFileSize(0L);       // 文件夹大小为0
        folder.setIsDir(1);           // 标记为文件夹
        folder.setIsDeleted(0);       // 正常状态

        // save() 是 ServiceImpl 提供的方法，执行 INSERT
        this.save(folder);
        return folder;
    }

    /**
     * 重命名文件或文件夹
     *
     * 权限校验：只能改自己的文件
     *
     * @param fileId  要改的文件ID
     * @param userId  当前用户ID
     * @param newName 新名称
     * @return true=成功，false=失败（文件不存在或不是你的）
     */
    @Override
    public boolean rename(Long fileId, Long userId, String newName) {
        // 先查出来
        FileEntity file = this.getById(fileId);

        // 校验：文件存在 + 是你自己的
        if (file == null || !file.getUserId().equals(userId)) {
            return false;
        }

        // 改名字
        file.setFileName(newName);
        // updateById() 按主键更新
        return this.updateById(file);
    }

    /**
     * 删除文件/文件夹（移到回收站）
     *
     * 不是真删除，只改两个字段：
     *   is_deleted = 1     → 标记为已删除
     *   deleted_at = 当前时间 → 记录删除时间（用于30天自动清理）
     *
     * 权限校验：只能删自己的文件
     */
    @Override
    public boolean deleteToRecycle(Long fileId, Long userId) {
        FileEntity file = this.getById(fileId);
        if (file == null || !file.getUserId().equals(userId)) {
            return false;
        }
        // 逻辑删除，不是物理删除
        file.setIsDeleted(1);
        file.setDeletedAt(LocalDateTime.now());
        return this.updateById(file);
    }

    /**
     * 根据ID查询文件（覆盖父类方法，与接口签名匹配）
     */
    @Override
    public FileEntity getById(Long fileId) {
        return super.getById(fileId);
    }

    /**
     * 上传文件（核心方法）
     *
     * 完整流程：
     *   ┌──────────────────────────────────────────┐
     *   │ ① 计算文件 MD5 指纹                       │
     *   │ ② 查数据库：这个 MD5 之前有人传过吗？      │
     *   │    ├── 有 → 秒传！跳过物理存储，直接建记录  │
     *   │    └── 没有 ↓                            │
     *   │ ③ 调用 StorageService 写入磁盘/云存储    │
     *   │ ④ 数据库保存文件记录（路径、大小、类型等）  │
     *   └──────────────────────────────────────────┘
     *
     * @param userId       上传者ID
     * @param parentId     目标文件夹ID（null=根目录）
     * @param originalName 原始文件名（如 "照片.jpg"）
     * @param data         文件字节数组
     * @param storageDir   存储目录（已废弃，改用 StorageService）
     * @return 保存后的文件实体
     */
    @Override
    public FileEntity uploadFile(Long userId, Long parentId, String originalName,
                                 byte[] data, String storageDir) throws Exception {
        // ===== ① 计算 MD5 =====
        // MD5 相当于文件的"指纹"，内容相同的文件 MD5 一定相同
        String md5 = FileUtil.md5(data);

        // ===== ② 秒传检测 =====
        // 查数据库：有没有未删除的、MD5 相同的文件？
        LambdaQueryWrapper<FileEntity> md5Wrapper = new LambdaQueryWrapper<>();
        md5Wrapper.eq(FileEntity::getMd5, md5)
                .eq(FileEntity::getIsDeleted, 0)  // 只看未被删除的
                .last("LIMIT 1");                  // 只取第一条

        FileEntity existFile = this.getOne(md5Wrapper);
        if (existFile != null) {
            // 🎯 秒传！磁盘上已经有这份文件了，不重复存
            // 只需要在当前用户的目录下新建一条数据库记录
            // 新记录的 storagePath 指向同一份物理文件
            FileEntity file = new FileEntity();
            file.setUserId(userId);
            file.setParentId(parentId);
            file.setFileName(originalName);
            file.setFileType(existFile.getFileType());
            file.setFileSize(existFile.getFileSize());
            file.setFileExt(existFile.getFileExt());
            file.setStoragePath(existFile.getStoragePath());  // 复用同一路径
            file.setMd5(md5);
            file.setIsDir(0);    // 是文件不是文件夹
            file.setIsDeleted(0);
            this.save(file);
            return file;
        }

        // ===== ③ 新文件：写入存储 =====
        // 这里通过 StorageService 接口调用，具体写到哪由配置决定：
        //   storage.type=local  → LocalStorageServiceImpl  → 本地磁盘
        //   storage.type=minio  → MinioStorageServiceImpl  → MinIO
        String storagePath = storageService.upload(data, originalName, userId);

        // ===== ④ 保存数据库记录 =====
        String ext = FileUtil.getExtension(originalName);  // 提取后缀

        FileEntity file = new FileEntity();
        file.setUserId(userId);
        file.setParentId(parentId);
        file.setFileName(originalName);
        file.setFileType(FileUtil.getFileType(ext));       // 根据后缀判断类型
        file.setFileSize((long) data.length);               // 文件大小
        file.setFileExt(ext);                                // 后缀名
        file.setStoragePath(storagePath);                    // 存储路径
        file.setMd5(md5);                                    // MD5 指纹
        file.setIsDir(0);     // 文件
        file.setIsDeleted(0); // 正常状态
        this.save(file);       // INSERT 到数据库
        return file;
    }

    @Override
    public FileEntity getFileById(Long fileId, Long userId) {
        FileEntity file = this.getById(fileId);
        if (file == null || !file.getUserId().equals(userId) || file.getIsDeleted() == 1) {
            return null;  // 文件不存在、不是你的、或在回收站
        }
        return file;
    }

    @Override
    public byte[] downloadFile(Long fileId, Long userId) throws Exception {
        // 1. 权限校验
        FileEntity file = this.getById(fileId);
        if (file == null || !file.getUserId().equals(userId) || file.getIsDeleted() == 1) {
            throw new IllegalArgumentException("文件不存在或无权访问");
        }
        if (file.getIsDir() == 1) {
            throw new IllegalArgumentException("不能下载文件夹");
        }

        // 2. 从存储服务读取文件
        return storageService.download(file.getStoragePath());
    }

    @Override
    public Map<String, Object> previewFile(Long fileId, Long userId) throws Exception {
        FileEntity file = this.getById(fileId);
        if (file == null || !file.getUserId().equals(userId) || file.getIsDeleted() == 1) {
            throw new IllegalArgumentException("文件不存在或无权访问");
        }

        Map<String, Object> result = new java.util.HashMap<>();
        result.put("fileName", file.getFileName());
        result.put("fileSize", file.getFileSize());
        result.put("fileType", file.getFileType());
        result.put("fileExt", file.getFileExt());

        // 文本类文件：读取内容返回
        if (file.getFileType() == 1) {  // 文本/代码
            byte[] data = storageService.download(file.getStoragePath());
            result.put("content", new String(data));
            result.put("previewType", "text");
        }
        // 图片类：返回可以直接访问的URL
        else if (file.getFileType() == 2) {
            result.put("previewType", "image");
            result.put("url", "/api/file/" + fileId + "/stream");
        }
        // 视频类
        else if (file.getFileType() == 3) {
            result.put("previewType", "video");
            result.put("url", "/api/file/" + fileId + "/stream");
        }
        // 音频类
        else if (file.getFileType() == 4) {
            result.put("previewType", "audio");
            result.put("url", "/api/file/" + fileId + "/stream");
        }
        // 其他
        else {
            result.put("previewType", "unsupported");
            result.put("msg", "该类型暂不支持预览，请下载查看");
        }

        return result;
    }

    @Override
    public List<FileEntity> listRecycle(Long userId) {
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileEntity::getUserId, userId)
                .eq(FileEntity::getIsDeleted, 1)  // 只看回收站的
                .orderByDesc(FileEntity::getDeletedAt);
        return this.list(wrapper);
    }

    @Override
    public boolean restore(Long fileId, Long userId) {
        FileEntity file = this.getById(fileId);
        if (file == null || !file.getUserId().equals(userId)) return false;
        file.setIsDeleted(0);
        file.setDeletedAt(null);
        return this.updateById(file);
    }

    @Override
    public boolean permanentDelete(Long fileId, Long userId) {
        FileEntity file = this.getById(fileId);
        if (file == null || !file.getUserId().equals(userId)) return false;
        // 只有文件才删磁盘，文件夹不占磁盘
        if (file.getIsDir() == 0) {
            storageService.delete(file.getStoragePath());
        }
        return this.removeById(fileId);  // 真删数据库记录
    }

    @Override
    public boolean clearRecycle(Long userId) {
        LambdaQueryWrapper<FileEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileEntity::getUserId, userId)
                .eq(FileEntity::getIsDeleted, 1);
        List<FileEntity> files = this.list(wrapper);
        for (FileEntity f : files) {
            if (f.getIsDir() == 0) {
                storageService.delete(f.getStoragePath());
            }
        }
        return this.remove(wrapper);
    }
}
