package com.airesume.mapper;

import com.airesume.domain.dto.UsageStatsDto;
import com.airesume.domain.entity.UsageLog;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

public interface UsageLogMapper extends BaseMapper<UsageLog> {

    @Select("SELECT TO_CHAR(created_at, 'YYYY-MM-DD') AS date, " +
            "COUNT(*) AS totalCalls, " +
            "COALESCE(SUM(input_tokens), 0) AS totalInputTokens, " +
            "COALESCE(SUM(output_tokens), 0) AS totalOutputTokens " +
            "FROM usage_logs " +
            "WHERE user_id = #{userId} AND created_at >= #{startDate} " +
            "GROUP BY TO_CHAR(created_at, 'YYYY-MM-DD') " +
            "ORDER BY date DESC")
    List<UsageStatsDto> dailyStats(@Param("userId") Long userId,
                                   @Param("startDate") LocalDateTime startDate);
}


    /*用 @Select 注解添加自定义聚合查询，按天分组统计调用量和 token 数。TO_CHAR 格式化日期为字符串，直接映射到 UsageStatsDto.date。COALESCE 确保 NULL 值转为 0。

        11-7. service/CryptoService.java*/