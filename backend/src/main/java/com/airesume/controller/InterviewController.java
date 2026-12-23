package com.airesume.controller;

import com.airesume.common.BizException;
import com.airesume.common.R;
import com.airesume.domain.dto.AnswerDto;
import com.airesume.domain.dto.InterviewSessionVo;
import com.airesume.domain.dto.InterviewStartDto;
import com.airesume.domain.entity.InterviewMessage;
import com.airesume.domain.entity.InterviewReport;
import com.airesume.domain.entity.InterviewSession;
import com.airesume.domain.entity.JobTarget;
import com.airesume.domain.entity.Resume;
import com.airesume.mapper.InterviewMessageMapper;
import com.airesume.mapper.InterviewReportMapper;
import com.airesume.mapper.InterviewSessionMapper;
import com.airesume.mapper.JobTargetMapper;
import com.airesume.mapper.ResumeMapper;
import com.airesume.security.CurrentUserId;
import com.airesume.service.InterviewReportService;
import com.airesume.service.ai.Interviewer;
import com.airesume.service.InterviewStateService;
import com.airesume.service.rag.Retriever;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
public class InterviewController {
    private final InterviewSessionMapper sessionMapper;
    private final InterviewMessageMapper messageMapper;
    private final InterviewReportMapper interviewReportMapper;
    private final ResumeMapper resumeMapper;
    private final JobTargetMapper targetMapper;
    private final Interviewer interviewer;
    private final Retriever retriever;
    private final ObjectMapper objectMapper;
    private final InterviewStateService stateService;
    private final InterviewReportService reportService;

    @PostMapping
    public R<?> start(@RequestBody @Valid InterviewStartDto dto,
                      @CurrentUserId Long uid) {
        JobTarget target = targetMapper.selectById(dto.getTargetId());
        if (target == null || !target.getUserId().equals(uid)) {
            throw new BizException(404, "目标职位不存在");
        }

        Resume resume = resumeMapper.selectById(target.getResumeId());
        if (resume == null) {
            throw new BizException(404, "简历不存在");
        }

        InterviewSession session = new InterviewSession();
        session.setUserId(uid);
        session.setResumeId(target.getResumeId());
        session.setTargetId(dto.getTargetId());
        session.setCurrentRound(1);
        session.setCurrentQuestionIdx(0);
        session.setStatus("ASKING");
        session.setExpireAt(LocalDateTime.now().plusHours(1));
        sessionMapper.insert(session);

        stateService.save(session);

        return R.ok(Map.of("id", session.getId(), "status", "ASKING"));
    }

    @GetMapping(value = "/{id}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable Long id, @CurrentUserId Long uid) {
        InterviewSession session = sessionMapper.selectById(id);
        if (session == null || !session.getUserId().equals(uid)) {
            throw new BizException(404, "面试会话不存在");
        }
        checkNotExpired(session);
        if (!"ASKING".equals(session.getStatus())) {
            throw new BizException(422, "当前状态不允许获取问题，状态需为ASKING");
        }

        SseEmitter emitter = new SseEmitter(0L);

        JobTarget target = targetMapper.selectById(session.getTargetId());
        Resume resume = resumeMapper.selectById(session.getResumeId());
        String kbContext = retriever.retrieve(uid, target.getTitle(), 3);

        StringBuilder questionBuilder = new StringBuilder();
        AtomicReference<Disposable> disposableRef = new AtomicReference<>();

        disposableRef.set(interviewer.askQuestion(
                        resume.getParsedJson(),
                        target.getJdText(),
                        kbContext,
                        session.getCurrentRound(),
                        session.getCurrentQuestionIdx(),
                        uid
                )
                .doOnNext(tok -> {
                    questionBuilder.append(tok);
                    try {
                        emitter.send(SseEmitter.event().data(tok));
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                        throw new RuntimeException(e);
                    }
                })
                .doOnComplete(() -> {
                    try {
                        InterviewMessage msg = new InterviewMessage();
                        msg.setSessionId(id);
                        msg.setUserId(uid);
                        msg.setRole("QUESTION");
                        msg.setContent(questionBuilder.toString());
                        msg.setRound(session.getCurrentRound());
                        msg.setQuestionIdx(session.getCurrentQuestionIdx());
                        messageMapper.insert(msg);

                        casUpdateStatus(session, "ANSWERING");
                        stateService.save(session);

                        emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                    } catch (Exception e) {
                        log.error("保存面试问题或更新状态失败, sessionId={}", id, e);
                        try {
                            emitter.send(SseEmitter.event().name("error").data("服务器内部错误，请重试"));
                        } catch (IOException ignored) {
                        }
                        emitter.completeWithError(e);
                    }
                })
                .doOnError(e -> {
                    log.warn("面试问题流式推送失败, sessionId={}", id, e);
                    emitter.completeWithError(e);
                })
                .subscribe());

        registerEmitterCallbacks(emitter, disposableRef);

        return emitter;
    }

    @PostMapping("/{id}/answer")
    public R<?> answer(@PathVariable Long id,
                       @RequestBody @Valid AnswerDto dto,
                       @CurrentUserId Long uid) {
        InterviewSession session = sessionMapper.selectById(id);
        if (session == null || !session.getUserId().equals(uid)) {
            throw new BizException(404, "面试会话不存在");
        }
        checkNotExpired(session);
        if (!"ANSWERING".equals(session.getStatus())) {
            throw new BizException(422, "当前状态不允许提交答案，状态需为ANSWERING");
        }

        InterviewMessage msg = new InterviewMessage();
        msg.setSessionId(id);
        msg.setUserId(uid);
        msg.setRole("ANSWER");
        msg.setContent(dto.getAnswer());
        msg.setRound(session.getCurrentRound());
        msg.setQuestionIdx(session.getCurrentQuestionIdx());
        messageMapper.insert(msg);

        return R.ok(Map.of("status", "ANSWERING"));
    }

    @GetMapping(value = "/{id}/feedback", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter feedback(@PathVariable Long id, @CurrentUserId Long uid) {
        InterviewSession session = sessionMapper.selectById(id);
        if (session == null || !session.getUserId().equals(uid)) {
            throw new BizException(404, "面试会话不存在");
        }
        checkNotExpired(session);
        if (!"ANSWERING".equals(session.getStatus())) {
            throw new BizException(422, "当前状态不允许获取反馈，状态需为ANSWERING");
        }

        SseEmitter emitter = new SseEmitter(0L);

        List<InterviewMessage> messages = messageMapper.selectList(
                new LambdaQueryWrapper<InterviewMessage>()
                        .eq(InterviewMessage::getSessionId, id)
                        .eq(InterviewMessage::getRound, session.getCurrentRound())
                        .eq(InterviewMessage::getQuestionIdx, session.getCurrentQuestionIdx())
                        .orderByAsc(InterviewMessage::getId));

        String question = "";
        String answer = "";
        for (InterviewMessage msg : messages) {
            if ("QUESTION".equals(msg.getRole())) question = msg.getContent();
            if ("ANSWER".equals(msg.getRole())) answer = msg.getContent();
        }

        String kbContext = retriever.retrieve(uid, question, 3);

        StringBuilder feedbackBuilder = new StringBuilder();
        AtomicReference<Disposable> disposableRef = new AtomicReference<>();

        disposableRef.set(interviewer.evaluateAnswer(question, answer, kbContext, uid)
                .doOnNext(tok -> {
                    feedbackBuilder.append(tok);
                    try {
                        emitter.send(SseEmitter.event().data(tok));
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                        throw new RuntimeException(e);
                    }
                })
                .doOnComplete(() -> {
                    try {
                        InterviewMessage feedbackMsg = new InterviewMessage();
                        feedbackMsg.setSessionId(id);
                        feedbackMsg.setUserId(uid);
                        feedbackMsg.setRole("FEEDBACK");
                        feedbackMsg.setContent(feedbackBuilder.toString());
                        feedbackMsg.setRound(session.getCurrentRound());
                        feedbackMsg.setQuestionIdx(session.getCurrentQuestionIdx());
                        messageMapper.insert(feedbackMsg);

                        advanceSession(session);

                        emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                    } catch (Exception e) {
                        log.error("保存面试反馈或推进状态失败, sessionId={}", id, e);
                        try {
                            emitter.send(SseEmitter.event().name("error").data("服务器内部错误，请重试"));
                        } catch (IOException ignored) {
                        }
                        emitter.completeWithError(e);
                    }
                })
                .doOnError(e -> {
                    log.warn("面试反馈流式推送失败, sessionId={}", id, e);
                    emitter.completeWithError(e);
                })
                .subscribe());

        registerEmitterCallbacks(emitter, disposableRef);

        return emitter;
    }

    @GetMapping("/{id}")
    public R<?> get(@PathVariable Long id, @CurrentUserId Long uid) {
        InterviewSession session = stateService.load(id);
        if (session == null) {
            session = sessionMapper.selectById(id);
        }
        if (session == null || !session.getUserId().equals(uid)) {
            throw new BizException(404, "面试会话不存在");
        }
        return R.ok(toVo(session));
    }

    @GetMapping("/{id}/messages")
    public R<?> messages(@PathVariable Long id, @CurrentUserId Long uid) {
        InterviewSession session = sessionMapper.selectById(id);
        if (session == null || !session.getUserId().equals(uid)) {
            throw new BizException(404, "面试会话不存在");
        }
        List<InterviewMessage> msgs = messageMapper.selectList(
                new LambdaQueryWrapper<InterviewMessage>()
                        .eq(InterviewMessage::getSessionId, id)
                        .orderByAsc(InterviewMessage::getId));
        return R.ok(msgs);
    }

    @GetMapping("/{id}/report")
    public R<?> report(@PathVariable Long id, @CurrentUserId Long uid) {
        InterviewSession session = sessionMapper.selectById(id);
        if (session == null || !session.getUserId().equals(uid)) {
            throw new BizException(404, "面试会话不存在");
        }

        InterviewReport report = interviewReportMapper.selectOne(
                new LambdaQueryWrapper<InterviewReport>().eq(InterviewReport::getSessionId, id));
        if (report == null) {
            throw new BizException(404, "面试报告尚未生成");
        }
        return R.ok(report);
    }

    @PostMapping("/{id}/pause")
    public R<?> pause(@PathVariable Long id, @CurrentUserId Long uid) {
        InterviewSession session = sessionMapper.selectById(id);
        if (session == null || !session.getUserId().equals(uid)) {
            throw new BizException(404, "面试会话不存在");
        }
        if (!"ASKING".equals(session.getStatus()) && !"ANSWERING".equals(session.getStatus())) {
            throw new BizException(422, "当前状态不允许暂停");
        }
        casUpdateStatus(session, "PAUSED");
        stateService.save(session);
        return R.ok(Map.of("status", "PAUSED"));
    }

    @PostMapping("/{id}/resume")
    public R<?> resume(@PathVariable Long id, @CurrentUserId Long uid) {
        InterviewSession session = sessionMapper.selectById(id);
        if (session == null || !session.getUserId().equals(uid)) {
            throw new BizException(404, "面试会话不存在");
        }
        checkNotExpired(session);
        if (!"PAUSED".equals(session.getStatus())) {
            throw new BizException(422, "当前状态不允许恢复");
        }

        String resumeStatus = determineResumeStatus(session);
        casUpdateStatus(session, resumeStatus);
        stateService.save(session);
        return R.ok(Map.of("status", resumeStatus));
    }

    private void registerEmitterCallbacks(SseEmitter emitter, AtomicReference<Disposable> disposableRef) {
        emitter.onCompletion(() -> {
            Disposable d = disposableRef.get();
            if (d != null && !d.isDisposed()) d.dispose();
        });
        emitter.onError(t -> {
            Disposable d = disposableRef.get();
            if (d != null && !d.isDisposed()) d.dispose();
        });
        emitter.onTimeout(() -> {
            Disposable d = disposableRef.get();
            if (d != null && !d.isDisposed()) d.dispose();
        });
    }

    private String determineResumeStatus(InterviewSession session) {
        List<InterviewMessage> currentMessages = messageMapper.selectList(
                new LambdaQueryWrapper<InterviewMessage>()
                        .eq(InterviewMessage::getSessionId, session.getId())
                        .eq(InterviewMessage::getRound, session.getCurrentRound())
                        .eq(InterviewMessage::getQuestionIdx, session.getCurrentQuestionIdx())
                        .orderByAsc(InterviewMessage::getId));

        boolean hasQuestion = false;
        boolean hasAnswer = false;
        boolean hasFeedback = false;
        for (InterviewMessage msg : currentMessages) {
            if ("QUESTION".equals(msg.getRole())) hasQuestion = true;
            if ("ANSWER".equals(msg.getRole())) hasAnswer = true;
            if ("FEEDBACK".equals(msg.getRole())) hasFeedback = true;
        }

        if (!hasQuestion || (hasQuestion && !hasAnswer)) {
            return "ASKING";
        }
        if (hasAnswer && !hasFeedback) {
            return "ANSWERING";
        }
        return "ASKING";
    }

    private void checkNotExpired(InterviewSession session) {
        if (session.getExpireAt() != null && session.getExpireAt().isBefore(LocalDateTime.now())) {
            throw new BizException(422, "面试会话已过期");
        }
        if ("EXPIRED".equals(session.getStatus()) || "DONE".equals(session.getStatus())) {
            throw new BizException(422, "面试会话已结束");
        }
    }

    private void casUpdateStatus(InterviewSession session, String newStatus) {
        int affected = sessionMapper.update(null,
                new LambdaUpdateWrapper<InterviewSession>()
                        .eq(InterviewSession::getId, session.getId())
                        .eq(InterviewSession::getStatus, session.getStatus())
                        .set(InterviewSession::getStatus, newStatus));
        if (affected == 0) {
            throw new BizException(409, "状态已变更，请刷新后重试");
        }
        session.setStatus(newStatus);
    }

    private void advanceSession(InterviewSession session) {
        int nextIdx = session.getCurrentQuestionIdx() + 1;
        int nextRound = session.getCurrentRound();

        if (nextIdx >= 10) {
            nextIdx = 0;
            nextRound++;
        }

        if (nextRound > 3) {
            int affected = sessionMapper.update(null,
                    new LambdaUpdateWrapper<InterviewSession>()
                            .eq(InterviewSession::getId, session.getId())
                            .eq(InterviewSession::getStatus, session.getStatus())
                            .set(InterviewSession::getStatus, "DONE"));
            if (affected > 0) {
                session.setStatus("DONE");
                reportService.generateFinalReport(session);
                stateService.delete(session.getId());
            }
        } else {
            int affected = sessionMapper.update(null,
                    new LambdaUpdateWrapper<InterviewSession>()
                            .eq(InterviewSession::getId, session.getId())
                            .eq(InterviewSession::getStatus, session.getStatus())
                            .set(InterviewSession::getCurrentRound, nextRound)
                            .set(InterviewSession::getCurrentQuestionIdx, nextIdx)
                            .set(InterviewSession::getStatus, "ASKING"));
            if (affected > 0) {
                session.setCurrentRound(nextRound);
                session.setCurrentQuestionIdx(nextIdx);
                session.setStatus("ASKING");
                stateService.save(session);
            }
        }
    }

    private InterviewSessionVo toVo(InterviewSession session) {
        InterviewSessionVo vo = new InterviewSessionVo();
        vo.setId(session.getId());
        vo.setCurrentRound(session.getCurrentRound());
        vo.setCurrentQuestionIdx(session.getCurrentQuestionIdx());
        vo.setStatus(session.getStatus());
        vo.setExpireAt(session.getExpireAt());
        vo.setCreatedAt(session.getCreatedAt());
        return vo;
    }
}