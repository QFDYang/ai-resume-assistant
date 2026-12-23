package com.airesume.service;

import com.airesume.common.BizException;
import com.airesume.domain.entity.AssessmentReport;
import com.airesume.domain.entity.PrepTask;
import com.airesume.mapper.AssessmentReportMapper;
import com.airesume.mapper.JobTargetMapper;
import com.airesume.mapper.PrepTaskMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrepTaskServiceTest {
    @Mock
    private PrepTaskMapper taskMapper;
    @Mock
    private JobTargetMapper targetMapper;
    @Mock
    private AssessmentReportMapper reportMapper;

    private PrepTaskService service;
    private final List<PrepTask> storedTasks = new ArrayList<>();

    @BeforeEach
    void setUp() {
        service = new PrepTaskService(taskMapper, targetMapper, reportMapper, new ObjectMapper());
    }

    @Test
    void reportGapsCreateDeduplicatedTasksAndRepeatedCallIsIdempotent() {
        when(taskMapper.selectList(any())).thenAnswer(invocation -> new ArrayList<>(storedTasks));
        doAnswer(invocation -> {
            PrepTask task = invocation.getArgument(0);
            task.setId((long) storedTasks.size() + 1);
            storedTasks.add(task);
            return 1;
        }).when(taskMapper).insert(any(PrepTask.class));
        AssessmentReport report = new AssessmentReport();
        report.setId(20L);
        report.setUserId(11L);
        report.setTargetId(7L);
        report.setStatus("DONE");
        report.setMatchJson("{\"gaps\":[\"SQL优化\",\"SQL优化\",\"系统设计\"]}");
        when(reportMapper.selectByIdForUpdate(20L)).thenReturn(report);

        List<PrepTask> first = service.createFromReport(20L, 11L);
        List<PrepTask> second = service.createFromReport(20L, 11L);

        assertEquals(2, first.size());
        assertEquals(2, second.size());
        assertEquals(2, storedTasks.size());
        assertEquals("补强：SQL优化", first.get(0).getTitle());
    }

    @Test
    void unfinishedReportCannotGenerateTasks() {
        AssessmentReport report = new AssessmentReport();
        report.setId(20L);
        report.setUserId(11L);
        report.setStatus("RUNNING");
        when(reportMapper.selectByIdForUpdate(20L)).thenReturn(report);

        BizException error = assertThrows(BizException.class, () -> service.createFromReport(20L, 11L));

        assertEquals(422, error.getCode());
        assertEquals(0, storedTasks.size());
    }

    @Test
    void reportFromAnotherUserIsNotAccessible() {
        AssessmentReport report = new AssessmentReport();
        report.setId(20L);
        report.setUserId(99L);
        when(reportMapper.selectByIdForUpdate(20L)).thenReturn(report);

        BizException error = assertThrows(BizException.class, () -> service.createFromReport(20L, 11L));

        assertEquals(404, error.getCode());
    }
}
