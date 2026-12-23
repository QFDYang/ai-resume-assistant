package com.airesume.service;

import com.airesume.common.BizException;
import com.airesume.domain.dto.PrepTaskCreateDto;
import com.airesume.domain.dto.PrepTaskUpdateDto;
import com.airesume.domain.dto.ReportSchema;
import com.airesume.domain.entity.AssessmentReport;
import com.airesume.domain.entity.JobTarget;
import com.airesume.domain.entity.PrepTask;
import com.airesume.mapper.AssessmentReportMapper;
import com.airesume.mapper.JobTargetMapper;
import com.airesume.mapper.PrepTaskMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PrepTaskService {
    private static final Set<String> TASK_STATUSES = Set.of("TODO", "IN_PROGRESS", "DONE");

    private final PrepTaskMapper taskMapper;
    private final JobTargetMapper targetMapper;
    private final AssessmentReportMapper reportMapper;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<PrepTask> list(Long userId) {
        List<PrepTask> tasks = taskMapper.selectList(
                new LambdaQueryWrapper<PrepTask>().eq(PrepTask::getUserId, userId));
        tasks.sort(Comparator.comparing(PrepTask::getDueDate,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(PrepTask::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())));
        return tasks;
    }

    @Transactional
    public PrepTask create(PrepTaskCreateDto dto, Long userId) {
        if (dto.getTargetId() != null) requireOwnedTarget(dto.getTargetId(), userId);
        PrepTask task = new PrepTask();
        task.setUserId(userId);
        task.setTargetId(dto.getTargetId());
        task.setTitle(dto.getTitle().strip());
        task.setDescription(dto.getDescription() == null ? null : dto.getDescription().strip());
        task.setDueDate(dto.getDueDate());
        task.setStatus("TODO");
        taskMapper.insert(task);
        return task;
    }

    @Transactional
    public PrepTask update(Long id, PrepTaskUpdateDto dto, Long userId) {
        PrepTask task = findOwned(id, userId);
        String status = dto.getStatus().strip().toUpperCase(Locale.ROOT);
        if (!TASK_STATUSES.contains(status)) throw new BizException(422, "无效的任务状态");
        task.setTitle(dto.getTitle().strip());
        task.setDescription(dto.getDescription() == null ? null : dto.getDescription().strip());
        task.setStatus(status);
        task.setDueDate(dto.getDueDate());
        taskMapper.updateById(task);
        return task;
    }

    @Transactional
    public void delete(Long id, Long userId) {
        taskMapper.deleteById(findOwned(id, userId).getId());
    }

    @Transactional
    public List<PrepTask> createFromReport(Long reportId, Long userId) {
        AssessmentReport report = reportMapper.selectByIdForUpdate(reportId);
        if (report == null || !userId.equals(report.getUserId())) {
            throw new BizException(404, "评估报告不存在");
        }
        if (!"DONE".equals(report.getStatus())) {
            throw new BizException(422, "评估报告尚未完成，暂时不能生成准备任务");
        }

        List<PrepTask> existing = tasksForReport(reportId, userId);
        if (!existing.isEmpty()) return existing;

        ReportSchema schema;
        try {
            schema = objectMapper.readValue(report.getMatchJson(), ReportSchema.class);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            throw new BizException(422, "评估报告内容不可用，无法生成准备任务");
        }
        if (schema.getGaps() == null || schema.getGaps().isEmpty()) return List.of();

        Set<String> gaps = new LinkedHashSet<>();
        for (String gap : schema.getGaps()) {
            if (gap != null && !gap.isBlank()) gaps.add(gap.strip());
        }
        for (String gap : gaps) {
            String title = "补强：" + gap;
            if (title.length() > 200) title = title.substring(0, 200);
            PrepTask task = new PrepTask();
            task.setUserId(userId);
            task.setTargetId(report.getTargetId());
            task.setSourceReportId(reportId);
            task.setTitle(title);
            task.setDescription("根据评估报告中的岗位差距制定。完成准备后，可重新评估进展。");
            task.setStatus("TODO");
            taskMapper.insert(task);
        }
        return tasksForReport(reportId, userId);
    }

    private List<PrepTask> tasksForReport(Long reportId, Long userId) {
        return taskMapper.selectList(new LambdaQueryWrapper<PrepTask>()
                .eq(PrepTask::getSourceReportId, reportId)
                .eq(PrepTask::getUserId, userId)
                .orderByAsc(PrepTask::getId));
    }

    private JobTarget requireOwnedTarget(Long targetId, Long userId) {
        JobTarget target = targetMapper.selectById(targetId);
        if (target == null || !userId.equals(target.getUserId())) {
            throw new BizException(404, "目标职位不存在");
        }
        return target;
    }

    private PrepTask findOwned(Long id, Long userId) {
        PrepTask task = taskMapper.selectById(id);
        if (task == null || !userId.equals(task.getUserId())) {
            throw new BizException(404, "准备任务不存在");
        }
        return task;
    }
}
