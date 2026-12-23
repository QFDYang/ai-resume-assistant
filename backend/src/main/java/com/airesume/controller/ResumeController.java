package com.airesume.controller;

import com.airesume.async.ResumeParseTask;
import com.airesume.common.BizException;
import com.airesume.common.R;
import com.airesume.domain.dto.ResumeVo;
import com.airesume.domain.entity.JobTarget;
import com.airesume.domain.entity.Resume;
import com.airesume.mapper.JobTargetMapper;
import com.airesume.mapper.ResumeMapper;
import com.airesume.security.CurrentUserId;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
public class ResumeController {
    private final ResumeMapper resumeMapper;
    private final ResumeParseTask parseTask;
    private final JobTargetMapper jobTargetMapper;

    @Value("${app.upload-dir}")
    private String uploadDir;

    @PostMapping
    public R<?> upload(@RequestParam MultipartFile file,
                       @CurrentUserId Long uid) throws IOException {
        if (file.isEmpty()) {
            throw new BizException(422, "文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new BizException(422, "文件名不能为空");
        }

        String lowerName = originalFilename.toLowerCase();
        if (!lowerName.endsWith(".pdf") && !lowerName.endsWith(".docx")) {
            throw new BizException(422, "仅支持 PDF 和 DOCX 格式");
        }

        String safeFilename = originalFilename.replaceAll("[^a-zA-Z0-9.\\-_]", "_");
        String storedFilename = uid + "_" + System.currentTimeMillis() + "_" + safeFilename;

        Path dir = Path.of(uploadDir);
        Files.createDirectories(dir);
        Path filePath = dir.resolve(storedFilename);
        file.transferTo(filePath.toFile());

        Resume resume = new Resume();
        resume.setUserId(uid);
        resume.setFilename(originalFilename);
        resume.setFilePath(filePath.toString());
        resume.setMimeType(file.getContentType());
        resume.setParseStatus("PENDING");
        resumeMapper.insert(resume);

        parseTask.parse(resume.getId());

        return R.ok(Map.of("id", resume.getId(), "status", "PENDING"));
    }

    @GetMapping("/{id}")
    public R<?> get(@PathVariable Long id, @CurrentUserId Long uid) {
        Resume resume = resumeMapper.selectById(id);
        if (resume == null || !resume.getUserId().equals(uid)) {
            throw new BizException(404, "简历不存在");
        }
        return R.ok(toVo(resume));
    }

    @GetMapping
    public R<?> list(@CurrentUserId Long uid) {
        List<Resume> resumes = resumeMapper.selectList(
                new LambdaQueryWrapper<Resume>().eq(Resume::getUserId, uid));
        List<ResumeVo> vos = resumes.stream().map(this::toListVo).toList();
        return R.ok(vos);
    }

    @DeleteMapping("/{id}")
    public R<?> delete(@PathVariable Long id, @CurrentUserId Long uid) {
        Resume resume = resumeMapper.selectById(id);
        if (resume == null || !resume.getUserId().equals(uid)) {
            throw new BizException(404, "简历不存在");
        }

        long targetCount = jobTargetMapper.selectCount(
                new LambdaQueryWrapper<JobTarget>().eq(JobTarget::getResumeId, id));
        if (targetCount > 0) {
            throw new BizException(422, "该简历关联了" + targetCount + "个目标职位，请先删除关联数据");
        }

        try {
            Files.deleteIfExists(Path.of(resume.getFilePath()));
        } catch (IOException e) {
            log.warn("删除简历文件失败: {}", resume.getFilePath(), e);
        }
        resumeMapper.deleteById(id);
        return R.ok();
    }

    @PostMapping("/{id}/reparse")
    public R<?> reparse(@PathVariable Long id, @CurrentUserId Long uid) {
        Resume resume = resumeMapper.selectById(id);
        if (resume == null || !resume.getUserId().equals(uid)) {
            throw new BizException(404, "简历不存在");
        }

        if (!"FAILED".equals(resume.getParseStatus()) && !"DONE".equals(resume.getParseStatus())) {
            throw new BizException(422, "当前状态不允许重新解析，仅解析失败或已完成时可重新解析");
        }

        resume.setParseStatus("PENDING");
        resume.setParseError(null);
        resume.setParsedJson(null);
        resume.setRawText(null);
        resumeMapper.updateById(resume);

        parseTask.parse(resume.getId());

        return R.ok(Map.of("id", resume.getId(), "status", "PENDING"));
    }

    @PutMapping("/{id}/default")
    public R<?> setDefault(@PathVariable Long id, @CurrentUserId Long uid) {
        Resume resume = resumeMapper.selectById(id);
        if (resume == null || !resume.getUserId().equals(uid)) {
            throw new BizException(404, "简历不存在");
        }

        resumeMapper.update(null,
                new LambdaUpdateWrapper<Resume>()
                        .eq(Resume::getUserId, uid)
                        .set(Resume::getIsDefault, false));

        resume.setIsDefault(true);
        resumeMapper.updateById(resume);

        return R.ok();
    }

    private ResumeVo toVo(Resume resume) {
        ResumeVo vo = new ResumeVo();
        vo.setId(resume.getId());
        vo.setFilename(resume.getFilename());
        vo.setMimeType(resume.getMimeType());
        vo.setRawText(resume.getRawText());
        vo.setParsedJson(resume.getParsedJson());
        vo.setParseStatus(resume.getParseStatus());
        vo.setParseError(resume.getParseError());
        vo.setIsDefault(resume.getIsDefault());
        vo.setCreatedAt(resume.getCreatedAt());
        vo.setUpdatedAt(resume.getUpdatedAt());
        return vo;
    }

    private ResumeVo toListVo(Resume resume) {
        ResumeVo vo = toVo(resume);
        vo.setRawText(null);
        return vo;
    }
}