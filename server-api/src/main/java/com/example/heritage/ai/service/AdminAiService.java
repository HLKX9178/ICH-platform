package com.example.heritage.ai.service;

import com.example.heritage.ai.entity.AiSession;
import com.example.heritage.ai.repository.AiChunkRepository;
import com.example.heritage.ai.repository.AiMessageRepository;
import com.example.heritage.ai.repository.AiSessionRepository;
import com.example.heritage.ai.vo.AdminSessionVO;
import com.example.heritage.ai.support.SourceCatalog;
import com.example.heritage.ai.vo.ChunkVO;
import com.example.heritage.common.enums.BusinessType;
import com.example.heritage.common.result.PageResult;
import com.example.heritage.common.page.PageRequests;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台：切片查看与索引重建。
 *
 * <p>重建入口是答辩前的兜底：改过 prompt、换过向量模型、或者怀疑入库漏了，
 * 点一次全量重建比逐个排查快得多。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAiService {

    private final RagService ragService;
    private final AiChunkRepository chunkRepository;
    private final AiSessionRepository sessionRepository;
    private final AiMessageRepository messageRepository;
    private final SourceCatalog sourceCatalog;

    @Transactional(readOnly = true)
    public PageResult<ChunkVO> chunks(BusinessType sourceType, int page, int size) {
        Page<com.example.heritage.ai.entity.AiChunk> result = chunkRepository.findBySourceTypeOrderByIdDesc(
                sourceType == null ? BusinessType.PROJECT : sourceType, PageRequests.of(page, size));
        List<ChunkVO> records = result.getContent().stream().map(ChunkVO::of).toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    /**
     * 全量重建。
     *
     * <p>逐条走 {@code indexSource}（每条一个事务），而不是一个大事务：
     * 中途某条来源的 embedding 失败，不该把已成功的全部回滚。</p>
     */
    public Map<String, Object> reindexAll() {
        Map<String, Object> report = new LinkedHashMap<>();
        long totalChunks = 0;
        long totalErrors = 0;

        for (BusinessType type : BusinessType.values()) {
            List<Long> ids = sourceCatalog.allIds(type);
            long chunks = 0;
            long errors = 0;
            for (Long id : ids) {
                try {
                    chunks += ragService.indexSource(type, id);
                } catch (Exception error) {
                    errors++;
                    log.warn("重建失败 type={} id={}", type, id, error);
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("sources", ids.size());
            row.put("chunks", chunks);
            row.put("errors", errors);
            report.put(type.name(), row);
            totalChunks += chunks;
            totalErrors += errors;
        }

        report.put("totalChunks", totalChunks);
        report.put("totalErrors", totalErrors);
        log.info("AI 知识库全量重建完成 chunks={} errors={}", totalChunks, totalErrors);
        return report;
    }

    public Map<String, Object> reindexOne(BusinessType type, Long sourceId) {
        int chunks = ragService.indexSource(type, sourceId);
        return Map.of("type", type.name(), "id", sourceId, "chunks", chunks);
    }

    /** 全部会话，按最后消息时间倒序；排查"答歪了"时先看这里 */
    @Transactional(readOnly = true)
    public PageResult<AdminSessionVO> sessions(int page, int size) {
        Page<AiSession> result = sessionRepository.findAllByOrderByLastMessageAtDesc(
                PageRequests.of(page, size));

        List<Long> sessionIds = result.getContent().stream().map(AiSession::getId).toList();
        Map<Long, Long> counts = new HashMap<>();
        if (!sessionIds.isEmpty()) {
            for (Object[] row : messageRepository.countBySessionIds(sessionIds)) {
                counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
            }
        }

        List<AdminSessionVO> records = result.getContent().stream()
                .map(session -> AdminSessionVO.of(session, counts.getOrDefault(session.getId(), 0L)))
                .toList();
        return PageResult.of(records, result.getTotalElements(), result.getNumber() + 1, result.getSize());
    }

    @Transactional(readOnly = true)
    public Map<String, Long> stats() {
        return ragService.stats();
    }
}
