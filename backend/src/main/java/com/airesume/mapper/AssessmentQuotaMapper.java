package com.airesume.mapper;

import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;

public interface AssessmentQuotaMapper {
    record Usage(int used, int occupied) {}

    @Select("""
            SELECT CAST(COUNT(*) FILTER (WHERE status = 'USED') AS INTEGER) AS used,
                   CAST(COUNT(*) AS INTEGER) AS occupied
            FROM assessment_quota_entries
            WHERE user_id = #{userId} AND quota_day = #{day}
              AND (status = 'USED' OR (status = 'RESERVED' AND report_id IS NOT NULL))
            """)
    @ConstructorArgs({@Arg(column = "used", javaType = int.class),
                      @Arg(column = "occupied", javaType = int.class)})
    Usage getUsage(@Param("userId") Long userId, @Param("day") LocalDate day);

    @Insert("""
            INSERT INTO assessment_quota_entries (report_id, user_id, quota_day, status)
            VALUES (#{reportId}, #{userId}, #{day}, 'RESERVED')
            """)
    void reserve(@Param("reportId") Long reportId, @Param("userId") Long userId,
                 @Param("day") LocalDate day);

    @Update("""
            UPDATE assessment_quota_entries SET status = #{status}
            WHERE report_id = #{reportId} AND status = 'RESERVED'
            """)
    void settle(@Param("reportId") Long reportId, @Param("status") String status);
}
