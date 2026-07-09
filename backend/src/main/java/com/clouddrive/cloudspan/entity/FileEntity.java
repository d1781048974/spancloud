package com.clouddrive.cloudspan.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("file")
public class FileEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;        // 所属用户

    private Long parentId;      // 父文件夹ID，null=根目录

    private String fileName;    // 文件名

    private Integer fileType;   // 0=文件夹 1=文本 2=图片 3=视频 4=音频 5=文档 6=其他

    private Long fileSize;      // 大小(字节)

    private String fileExt;     // 后缀名

    private String storagePath; // 物理存储路径

    private String md5;         // 文件MD5

    private Integer isDir;      // 0=文件 1=文件夹

    private Integer isDeleted;  // 0=正常 1=回收站

    private LocalDateTime deletedAt;    // 删除时间

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}