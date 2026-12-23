package com.airesume.service;

import com.airesume.common.BizException;
import com.airesume.domain.dto.ApplicationUpdateDto;
import com.airesume.domain.dto.ApplicationVo;
import com.airesume.domain.entity.JobApplication;
import com.airesume.domain.entity.JobTarget;
import com.airesume.domain.enums.ApplicationStage;
import com.airesume.mapper.JobApplicationMapper;
import com.airesume.mapper.JobTargetMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class JobApplicationService {
    private final JobApplicationMapper applicationMapper;
    private final JobTargetMapper targetMapper;

    @Transactional(readOnly = true)
    public List<ApplicationVo> list(Long userId) {
        List<JobApplication> applications = applicationMapper.selectList(
                new LambdaQueryWrapper<JobApplication>()
                        .eq(JobApplication::getUserId, userId)
                        .orderByDesc(JobApplication::getUpdatedAt));
        if (applications.isEmpty()) return List.of();

        List<Long> targetIds = applications.stream().map(JobApplication::getTargetId).toList();
        Map<Long, JobTarget> targets = new HashMap<>();
        targetMapper.selectBatchIds(targetIds).forEach(target -> targets.put(target.getId(), target));
        return applications.stream()
                .map(application -> toVo(application, targets.get(application.getTargetId())))
                .filter(vo -> vo.getTitle() != null)
                .toList();
    }

    @Transactional
    public ApplicationVo add(Long targetId, Long userId) {
        JobTarget target = targetMapper.selectById(targetId);
        if (target == null || !userId.equals(target.getUserId())) {
            throw new BizException(404, "目标职位不存在");
        }

        JobApplication existing = applicationMapper.selectOne(
                new LambdaQueryWrapper<JobApplication>().eq(JobApplication::getTargetId, targetId));
        if (existing != null) {
            if (!userId.equals(existing.getUserId())) throw new BizException(404, "目标职位不存在");
            return toVo(existing, target);
        }

        JobApplication application = new JobApplication();
        application.setTargetId(targetId);
        application.setUserId(userId);
        application.setStage(ApplicationStage.SAVED.name());
        applicationMapper.insert(application);
        return toVo(application, target);
    }

    @Transactional
    public ApplicationVo update(Long id, ApplicationUpdateDto dto, Long userId) {
        JobApplication application = findOwned(id, userId);
        String stage = dto.getStage().strip().toUpperCase(Locale.ROOT);
        if (!ApplicationStage.contains(stage)) {
            throw new BizException(422, "无效的求职阶段");
        }
        application.setStage(stage);
        application.setAppliedAt(dto.getAppliedAt());
        application.setNextActionAt(dto.getNextActionAt());
        application.setNotes(dto.getNotes() == null ? null : dto.getNotes().strip());
        applicationMapper.updateById(application);
        return toVo(application, targetMapper.selectById(application.getTargetId()));
    }

    @Transactional
    public void delete(Long id, Long userId) {
        JobApplication application = findOwned(id, userId);
        applicationMapper.deleteById(application.getId());
    }

    private JobApplication findOwned(Long id, Long userId) {
        JobApplication application = applicationMapper.selectById(id);
        if (application == null || !userId.equals(application.getUserId())) {
            throw new BizException(404, "求职跟踪记录不存在");
        }
        return application;
    }

    private ApplicationVo toVo(JobApplication application, JobTarget target) {
        ApplicationVo vo = new ApplicationVo();
        vo.setId(application.getId());
        vo.setTargetId(application.getTargetId());
        vo.setStage(application.getStage());
        vo.setAppliedAt(application.getAppliedAt());
        vo.setNextActionAt(application.getNextActionAt());
        vo.setNotes(application.getNotes());
        vo.setCreatedAt(application.getCreatedAt());
        vo.setUpdatedAt(application.getUpdatedAt());
        if (target != null) {
            vo.setResumeId(target.getResumeId());
            vo.setTitle(target.getTitle());
            vo.setCompany(target.getCompany());
        }
        return vo;
    }
}
