package com.clouddrive.cloudspan.service.impl;

import com.clouddrive.cloudspan.config.StorageProperties;
import com.clouddrive.cloudspan.service.StorageService;
import com.clouddrive.cloudspan.util.FileUtil;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 本地磁盘存储实现
 *
 * 文件存储结构：
 *   {basePath}/          ← 配置的根目录，如 E:/cloud/storage
 *     └── 1/              ← 用户ID作为子目录，不同用户隔离
 *          ├── 1718000001.jpg
 *          ├── 1718000002.png
 *          └── ...
 *
 * 存储路径只存相对路径（如 "1/1718000001.jpg"），不存绝对路径
 * 好处：以后迁移存储位置，只改 basePath，数据库记录不用动
 */
@Service
public class LocalStorageServiceImpl implements StorageService {

    /** 从配置文件读取的存储根目录 */
    private final String basePath;

    /**
     * 构造器注入 StorageProperties
     * Spring 会自动传入读取了 yml 配置的 StorageProperties 实例
     */
    public LocalStorageServiceImpl(StorageProperties props) {
        this.basePath = props.getLocal().getBasePath();
    }

    /**
     * 上传文件到本地磁盘
     *
     * 流程：
     *   1. 提取文件后缀（如 .jpg）
     *   2. 生成存储路径：{userId}/{时间戳}{后缀}
     *   3. 检查目录是否存在，不存在则创建
     *   4. 将字节数组写入磁盘
     *   5. 返回相对路径存到数据库
     */
    @Override
    public String upload(byte[] data, String filename, Long userId) throws Exception {
        // 提取后缀，如 "hello.jpg" → ".jpg"
        String ext = FileUtil.getExtension(filename);

        // 生成相对路径：1/1718000000123.jpg
        // 用时间戳保证文件名不重复
        String relativePath = userId + "/" + System.currentTimeMillis() + ext;

        // 拼接成绝对路径：E:/cloud/storage/1/1718000000123.jpg
        Path fullPath = Paths.get(basePath, relativePath);

        // 如果父目录不存在（如第一次上传的用户），递归创建
        Path dir = fullPath.getParent();
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }

        // 写入磁盘
        Files.write(fullPath, data);

        // 只返回相对路径存数据库
        // 好处：以后 basePath 从 E:/cloud/storage 改成 D:/data
        //       数据库记录不用改，只改配置文件
        return relativePath;
    }

    /**
     * 从本地磁盘下载文件
     * 把相对路径拼上 basePath 得到绝对路径，读取全部字节返回
     */
    @Override
    public byte[] download(String storagePath) throws Exception {
        return Files.readAllBytes(Paths.get(basePath, storagePath));
    }

    /**
     * 从本地磁盘删除文件
     * deleteIfExists：文件存在就删并返回 true，不存在返回 false
     */
    @Override
    public boolean delete(String storagePath) {
        try {
            return Files.deleteIfExists(Paths.get(basePath, storagePath));
        } catch (Exception e) {
            return false;
        }
    }
}
