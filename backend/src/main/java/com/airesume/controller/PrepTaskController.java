package com.airesume.controller;

import com.airesume.common.R;
import com.airesume.domain.dto.PrepTaskCreateDto;
import com.airesume.domain.dto.PrepTaskUpdateDto;
import com.airesume.domain.entity.PrepTask;
import com.airesume.security.CurrentUserId;
import com.airesume.service.PrepTaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/prep-tasks")
@RequiredArgsConstructor
public class PrepTaskController {
    private final PrepTaskService taskService;

    @GetMapping
    public R<List<PrepTask>> list(@CurrentUserId Long userId) {
        return R.ok(taskService.list(userId));
    }

    @PostMapping
    public R<PrepTask> create(@RequestBody @Valid PrepTaskCreateDto dto,
                              @CurrentUserId Long userId) {
        return R.ok(taskService.create(dto, userId));
    }

    @PutMapping("/{id}")
    public R<PrepTask> update(@PathVariable Long id,
                              @RequestBody @Valid PrepTaskUpdateDto dto,
                              @CurrentUserId Long userId) {
        return R.ok(taskService.update(id, dto, userId));
    }

    @DeleteMapping("/{id}")
    public R<?> delete(@PathVariable Long id, @CurrentUserId Long userId) {
        taskService.delete(id, userId);
        return R.ok();
    }

    @PostMapping("/from-report/{reportId}")
    public R<List<PrepTask>> fromReport(@PathVariable Long reportId,
                                        @CurrentUserId Long userId) {
        return R.ok(taskService.createFromReport(reportId, userId));
    }
}
