package com.airesume.mapper;

import com.airesume.domain.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserMapper extends BaseMapper<User> {
    @Select("SELECT id FROM users WHERE id = #{id} FOR NO KEY UPDATE")
    Long lockForAssessment(@Param("id") Long id);
}