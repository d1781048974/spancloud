package com.clouddrive.cloudspan.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data //自动生成 getter/setter/toString
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id; //用户id

    private String username; //用户名

    private String password; //用户密码

    private String email; //用户邮箱

    private Long totalSpace;    // 总空间 默认1G

    private Long usedSpace;     // 已用空间

    private String role;        // USER 或 ADMIN

    private Integer status;     // 1正常 0禁用

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}