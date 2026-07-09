package com.clouddrive.cloudspan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.clouddrive.cloudspan.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
    // 继承 BaseMapper 后，CRUD 全部自动生成
    // 不需要写任何方法！
}