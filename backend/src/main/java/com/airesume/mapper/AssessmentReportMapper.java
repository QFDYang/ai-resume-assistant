package com.airesume.mapper;

import com.airesume.domain.entity.AssessmentReport;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface AssessmentReportMapper extends BaseMapper<AssessmentReport> {
    @Select("SELECT * FROM assessment_reports WHERE id = #{id} FOR UPDATE")
    AssessmentReport selectByIdForUpdate(@Param("id") Long id);
}