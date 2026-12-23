package com.airesume.service;

import com.airesume.common.BizException;
import com.airesume.domain.dto.ApplicationUpdateDto;
import com.airesume.domain.entity.JobApplication;
import com.airesume.domain.entity.JobTarget;
import com.airesume.mapper.JobApplicationMapper;
import com.airesume.mapper.JobTargetMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {
    @Mock
    private JobApplicationMapper applicationMapper;
    @Mock
    private JobTargetMapper targetMapper;
    @InjectMocks
    private JobApplicationService service;

    @Test
    void addReturnsExistingRecordInsteadOfDuplicatingIt() {
        JobTarget target = new JobTarget();
        target.setId(7L);
        target.setUserId(11L);
        target.setTitle("后端工程师");
        JobApplication existing = new JobApplication();
        existing.setId(3L);
        existing.setTargetId(7L);
        existing.setUserId(11L);
        existing.setStage("APPLIED");
        when(targetMapper.selectById(7L)).thenReturn(target);
        when(applicationMapper.selectOne(any())).thenReturn(existing);

        var result = service.add(7L, 11L);

        assertEquals(3L, result.getId());
        assertEquals("APPLIED", result.getStage());
        verify(applicationMapper, never()).insert(any(JobApplication.class));
    }

    @Test
    void updateRejectsUnknownStage() {
        JobApplication application = new JobApplication();
        application.setId(4L);
        application.setUserId(11L);
        when(applicationMapper.selectById(4L)).thenReturn(application);
        ApplicationUpdateDto dto = new ApplicationUpdateDto();
        dto.setStage("UNKNOWN");

        BizException error = assertThrows(BizException.class, () -> service.update(4L, dto, 11L));

        assertEquals(422, error.getCode());
        verify(applicationMapper, never()).updateById(any(JobApplication.class));
    }

    @Test
    void updateDoesNotExposeAnotherUsersRecord() {
        JobApplication application = new JobApplication();
        application.setId(4L);
        application.setUserId(99L);
        when(applicationMapper.selectById(4L)).thenReturn(application);
        ApplicationUpdateDto dto = new ApplicationUpdateDto();
        dto.setStage("APPLIED");

        BizException error = assertThrows(BizException.class, () -> service.update(4L, dto, 11L));

        assertEquals(404, error.getCode());
    }
}
