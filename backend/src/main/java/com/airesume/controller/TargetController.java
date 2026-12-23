package com.airesume.controller;

import com.airesume.common.BizException;
import com.airesume.common.R;
import com.airesume.domain.dto.TargetDto;
import com.airesume.domain.entity.JobTarget;
import com.airesume.domain.entity.Resume;
import com.airesume.mapper.JobTargetMapper;
import com.airesume.mapper.ResumeMapper;
import com.airesume.security.CurrentUserId;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.text.Normalizer;
import java.util.List;

@RestController
@RequestMapping("/api/resumes/{rid}/targets")
@RequiredArgsConstructor
public class TargetController {
    private final JobTargetMapper targetMapper;
    private final ResumeMapper resumeMapper;

    @PostMapping
    public R<?> add(@PathVariable Long rid,
                    @RequestBody @Valid TargetDto dto,
                    @CurrentUserId Long uid) {
        Resume resume = resumeMapper.selectById(rid);
        if (resume == null || !resume.getUserId().equals(uid)) {
            throw new BizException(404, "简历不存在");
        }

        JobTarget target = new JobTarget();
        target.setResumeId(rid);
        target.setUserId(uid);
        target.setTitle(dto.getTitle());
        target.setCompany(dto.getCompany());
        target.setJdText(cleanJd(dto.getJdText()));
        targetMapper.insert(target);
        return R.ok(target.getId());
    }

    @GetMapping
    public R<?> list(@PathVariable Long rid,
                     @CurrentUserId Long uid) {
        Resume resume = resumeMapper.selectById(rid);
        if (resume == null || !resume.getUserId().equals(uid)) {
            throw new BizException(404, "简历不存在");
        }
        List<JobTarget> targets = targetMapper.selectList(
                new LambdaQueryWrapper<JobTarget>().eq(JobTarget::getResumeId, rid));
        return R.ok(targets);
    }

    @GetMapping("/{tid}")
    public R<?> get(@PathVariable Long rid,
                    @PathVariable Long tid,
                    @CurrentUserId Long uid) {
        JobTarget target = targetMapper.selectById(tid);
        if (target == null || !target.getResumeId().equals(rid) || !target.getUserId().equals(uid)) {
            throw new BizException(404, "目标职位不存在");
        }
        return R.ok(target);
    }

    @PutMapping("/{tid}")
    public R<?> update(@PathVariable Long rid,
                       @PathVariable Long tid,
                       @RequestBody @Valid TargetDto dto,
                       @CurrentUserId Long uid) {
        JobTarget target = targetMapper.selectById(tid);
        if (target == null || !target.getResumeId().equals(rid) || !target.getUserId().equals(uid)) {
            throw new BizException(404, "目标职位不存在");
        }
        target.setTitle(dto.getTitle());
        target.setCompany(dto.getCompany());
        target.setJdText(cleanJd(dto.getJdText()));
        targetMapper.updateById(target);
        return R.ok();
    }

    @DeleteMapping("/{tid}")
    public R<?> delete(@PathVariable Long rid,
                       @PathVariable Long tid,
                       @CurrentUserId Long uid) {
        JobTarget target = targetMapper.selectById(tid);
        if (target == null || !target.getResumeId().equals(rid) || !target.getUserId().equals(uid)) {
            throw new BizException(404, "目标职位不存在");
        }
        targetMapper.deleteById(tid);
        return R.ok();
    }

    private String cleanJd(String jd) {
        String normalized = Normalizer.normalize(jd, Normalizer.Form.NFKC);
        String cleaned = normalized.replaceAll("\\s+", " ").strip();
        if (cleaned.length() > 8000) {
            cleaned = cleaned.substring(0, 8000);
        }
        return cleaned;
    }
}