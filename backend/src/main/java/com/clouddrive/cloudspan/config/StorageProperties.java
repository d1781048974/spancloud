package com.clouddrive.cloudspan.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 存储配置类
 * 自动读取 application.yml 中 storage 开头的配置
 *
 * 例如 yml 中写：
 *   storage:
 *     type: local
 *     local:
 *       base-path: E:/cloud/storage
 * 会自动注入到这个类的对应字段上
 */
@Component
@ConfigurationProperties(prefix = "storage")  // 绑定 yml 中 storage.* 的配置
public class StorageProperties {

    /**
     * 存储类型，对应 yml 中 storage.type
     * local     = 本地磁盘
     * minio     = MinIO 对象存储（兼容 S3）
     * aliyun-oss = 阿里云 OSS
     */
    private String type = "local";

    /** 本地存储的配置，嵌套对象，对应 yml 中 storage.local */
    private Local local = new Local();

    /**
     * 本地存储的具体配置
     */
    public static class Local {
        /** 文件存放的根目录，对应 yml 中 storage.local.base-path */
        private String basePath = "E:/cloud/storage";

        public String getBasePath() { return basePath; }
        public void setBasePath(String basePath) { this.basePath = basePath; }
    }

    // ========== getter / setter ==========
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Local getLocal() { return local; }
    public void setLocal(Local local) { this.local = local; }
}
