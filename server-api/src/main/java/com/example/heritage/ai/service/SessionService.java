package com.example.heritage.ai.service;

import com.example.heritage.ai.entity.AiMessage;
import com.example.heritage.ai.entity.AiSession;
import com.example.heritage.ai.repository.AiMessageRepository;
import com.example.heritage.ai.repository.AiSessionRepository;
import com.example.heritage.ai.vo.AiMessageVO;
import com.example.heritage.ai.vo.AiSessionVO;
import com.example.heritage.common.exception.BizException;
import com.example.heritage.common.page.PageRequests;
import com.example.heritage.common.result.ErrorCode;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 会话与消息的查询。
 *
 * <p>所有方法都从登录态取账号，路径里不出现 accountId ——
 * 这样不存在"传别人 ID 看别人会话"的入口，越权在实现层就不可能发生。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private final AiSessionRepository sessionRepository;
    private final AiMessageRepository messageRepository;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public PageResult<AiSessionVO> mySessions(int page, int size) {
        Long accountId = SecurityUtils.currentAccountId();
        Page<AiSession> result = sessionRepository.findByAccountIdOrderByLastMessageAtDesc(
                accountId, PageRequests.of(page, size));
        return PageResult.of(result.getContent().stream().map(AiSessionVO::of).toList(),
                result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    @Transactional(readOnly = true)
    public PageResult<AiMessageVO> messages(Long sessionId, int page, int size) {
        Long accountId = SecurityUtils.currentAccountId();
        sessionRepository.findByIdAndAccountId(sessionId, accountId)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "会话不存在"));

        Page<AiMessage> result = messageRepository.findBySessionIdOrderByIdAsc(
                sessionId, PageRequests.of(page, size));
        List<AiMessageVO> records = result.getContent().stream().map(this::toVO).toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    /**
     * 删会话。
     *
     * <p>消息由数据库外键级联删除（{@code on delete cascade}），不在这里逐条删：
     * 一个会话几十条消息，逐条删既慢又可能删一半失败。</p>
     */
    @Transactional
    public void remove(Long sessionId) {
        Long accountId = SecurityUtils.currentAccountId();
        AiSession session = sessionRepository.findByIdAndAccountId(sessionId, accountId)
                .orElseThrow(() -> BizException.of(ErrorCode.NOT_FOUND, "会话不存在"));
        sessionRepository.delete(session);
        log.info("删除 AI 会话 id={} account={}", sessionId, accountId);
    }

    @SuppressWarnings("unchecked")
    private AiMessageVO toVO(AiMessage message) {
        return new AiMessageVO(message.getId(), message.getRole(), message.getContent(),
                parseList(message.getImages()), parseList(message.getSources()), message.getCreatedAt());
    }

    private List<Map<String, Object>> parseList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, List.class);
        } catch (Exception error) {
            // 历史数据格式异常不该让整页 500，降级成空列表
            log.warn("消息 JSON 解析失败，按空列表返回", error);
            return List.of();
        }
    }
}
