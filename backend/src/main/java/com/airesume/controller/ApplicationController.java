package com.airesume.controller;

import com.airesume.common.R;
import com.airesume.domain.dto.ApplicationCreateDto;
import com.airesume.domain.dto.ApplicationUpdateDto;
import com.airesume.domain.dto.ApplicationVo;
import com.airesume.service.JobApplicationService;
import com.airesume.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {
    private final JobApplicationService applicationService;

    @GetMapping
    public R<List<ApplicationVo>> list(@CurrentUserId Long userId) {
        return R.ok(applicationService.list(userId));
    }

    @PostMapping
    public R<ApplicationVo> add(@RequestBody @Valid ApplicationCreateDto dto,
                                @CurrentUserId Long userId) {
        return R.ok(applicationService.add(dto.getTargetId(), userId));
    }

    @PutMapping("/{id}")
    public R<ApplicationVo> update(@PathVariable Long id,
                                   @RequestBody @Valid ApplicationUpdateDto dto,
                                   @CurrentUserId Long userId) {
        return R.ok(applicationService.update(id, dto, userId));
    }

    @DeleteMapping("/{id}")
    public R<?> delete(@PathVariable Long id, @CurrentUserId Long userId) {
        applicationService.delete(id, userId);
        return R.ok();
    }
}
