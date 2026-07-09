package com.clouddrive.cloudspan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.clouddrive.cloudspan.entity.Share;
import org.apache.ibatis.annotations.Mapper;

/**
 * 分享数据访问层
 * 继承 BaseMapper<Share> 自动获得：
 *   insert / selectById / selectList / updateById / deleteById
 * 不需要写任何方法，MyBatis-Plus 自动生成 SQL
 */
@Mapper
public interface ShareMapper extends BaseMapper<Share> {
}
