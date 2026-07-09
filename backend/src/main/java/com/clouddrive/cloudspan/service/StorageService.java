package com.clouddrive.cloudspan.service;

/**
 * 文件存储抽象层（接口）
 *
 * 目的：把"文件存哪里"这件事从业务逻辑中解耦出来
 *       FileService 只管"上传了什么文件"，不管"文件存到哪个磁盘/云服务"
 *
 * 当前实现：LocalStorageServiceImpl  → 存到本地磁盘
 * 未来扩展：MinioStorageServiceImpl  → 存到 MinIO（兼容 S3 协议）
 *          AliyunOssStorageServiceImpl → 存到阿里云 OSS
 *
 * 切换方式：只需改 application.yml 中 storage.type，业务代码零改动
 */
public interface StorageService {

    /**
     * 上传文件
     * @param data     文件的字节数组
     * @param filename 原始文件名（用于提取后缀）
     * @param userId   用户ID（用于按用户隔离目录）
     * @return 存储路径（相对路径，如 "1/1718000000.jpg"）
     */
    String upload(byte[] data, String filename, Long userId) throws Exception;

    /**
     * 下载文件
     * @param storagePath 上传时返回的存储路径
     * @return 文件的字节数组
     */
    byte[] download(String storagePath) throws Exception;

    /**
     * 删除文件
     * @param storagePath 上传时返回的存储路径
     * @return 是否删除成功
     */
    boolean delete(String storagePath);
}
