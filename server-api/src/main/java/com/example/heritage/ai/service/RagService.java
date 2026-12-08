package com.example.heritage.ai.service;

import com.example.heritage.ai.provider.EmbeddingClient;
import com.example.heritage.ai.repository.AiChunkRepository;
import com.example.heritage.ai.support.Chunker;
import com.example.heritage.ai.support.AiRuntime;
import com.example.heritage.ai.support.SourceCatalog;
import com.example.heritage.ai.support.Vectors;
import com.example.heritage.common.enums.BusinessType;
import com.example.heritage.config.AiProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * RAG 的入库与检索。
 *
 * <p>入库是"先删后插"而不是"对比更新"：一条内容的切块边界会随正文长度变化而整体移动，
 * 逐块 diff 的复杂度远高于直接重建，而单条内容只有几块，代价可以忽略。</p>
 *
 * <p>检索先取 {@code topK × 3} 个候选再过滤：切片是入库时的快照，
 * 内容可能已经下架，必须在返回前用实时状态复核，否则会出现"引用了一条已下架的项目"。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    /**
     * 标题命中给一个高于离线向量相似度的分值。
     *
     * <p>这个数没有物理含义，只表示"优先级"：离线模式下余弦值通常落在 0.1~0.3，
     * 标题命中说明问题里明确点了这个实体，应该排在最前。在线模式下不走这条路径。</p>
     */
    private static final double TITLE_HIT_SCORE = 0.9;

    private final AiChunkRepository chunkRepository;
    private final EmbeddingClient embeddingClient;
    private final SourceCatalog sourceCatalog;
    private final AiRuntime runtime;
    private final AiProperties properties;
    private final ObjectMapper objectMapper;

    /**
     * 命中片段。
     *
     * @param score 余弦相似度，1 最近；离线模式下这个值只有相对意义
     */
    public record RetrievedChunk(Long chunkId, BusinessType sourceType, Long sourceId,
                                 String title, String content, double score) {
    }

    /**
     * 索引一条来源。不可见或正文为空时会清空它的旧切片 ——
     * 下架后残留的切片是"AI 引用已下架内容"的根源。
     *
     * @return 本次写入的块数，0 表示被清空或无可索引内容
     */
    @Transactional
    public int indexSource(BusinessType type, Long sourceId) {
        chunkRepository.deleteBySource(type.name(), sourceId);

        SourceCatalog.SourceDoc doc = sourceCatalog.load(type, sourceId).orElse(null);
        if (doc == null || !doc.visible()) {
            return 0;
        }

        List<String> chunks = Chunker.split(doc.title(), doc.body());
        if (chunks.isEmpty()) {
            log.debug("来源无可索引正文 type={} id={}", type, sourceId);
            return 0;
        }

        List<float[]> vectors = embeddingClient.embed(chunks);
        if (vectors.size() != chunks.size()) {
            // 数量对不上说明供应商返回结构异常，宁可不入库也不要错位写入
            log.warn("向量数量与切块数量不一致，跳过入库 type={} id={} chunks={} vectors={}",
                    type, sourceId, chunks.size(), vectors.size());
            return 0;
        }

        String metadata = toJson(doc.metadata());
        for (int i = 0; i < chunks.size(); i++) {
            chunkRepository.insertChunk(type.name(), sourceId, i, doc.title(), chunks.get(i),
                    Vectors.toPg(vectors.get(i)), metadata);
        }
        log.info("知识入库 type={} id={} chunks={}", type, sourceId, chunks.size());
        return chunks.size();
    }

    /** 单条来源重建（后台按钮用），返回块数 */
    @Transactional
    public int reindexSource(BusinessType type, Long sourceId) {
        return indexSource(type, sourceId);
    }

    /**
     * 检索。
     *
     * @param query 用户问题原文
     * @param topK  期望返回条数；内部会多取一些再过滤
     */
    @Transactional(readOnly = true)
    public List<RetrievedChunk> retrieve(String query, int topK) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        int want = Math.max(1, topK);
        List<String> types = List.of(BusinessType.PROJECT.name(), BusinessType.INHERITOR.name(),
                BusinessType.WORK.name(), BusinessType.ARTICLE.name(),
                BusinessType.ACTIVITY.name(), BusinessType.PRODUCT.name());

        List<RetrievedChunk> candidates = new ArrayList<>();

        // 离线模式的向量是字符哈希，实体名容易被稀释，先用标题命中兜一层
        if (runtime.offline()) {
            for (Object[] row : chunkRepository.searchByTitleInQuery(query, types, want)) {
                candidates.add(new RetrievedChunk(
                        ((Number) row[0]).longValue(),
                        BusinessType.valueOf(String.valueOf(row[1])),
                        ((Number) row[2]).longValue(),
                        row[3] == null ? null : String.valueOf(row[3]),
                        String.valueOf(row[4]),
                        TITLE_HIT_SCORE));
            }
        }

        float[] queryVector = embeddingClient.embed(List.of(query)).get(0);
        List<Object[]> rows = chunkRepository.search(Vectors.toPg(queryVector), types, want * 3);
        for (Object[] row : rows) {
            long chunkId = ((Number) row[0]).longValue();
            if (candidates.stream().anyMatch(item -> item.chunkId() == chunkId)) {
                continue;
            }
            candidates.add(new RetrievedChunk(
                    chunkId,
                    BusinessType.valueOf(String.valueOf(row[1])),
                    ((Number) row[2]).longValue(),
                    row[3] == null ? null : String.valueOf(row[3]),
                    String.valueOf(row[4]),
                    row[5] == null ? 0 : ((Number) row[5]).doubleValue()));
        }
        if (candidates.isEmpty()) {
            return List.of();
        }

        // 按类型批量复核可见性
        Map<BusinessType, Set<Long>> visibleCache = new LinkedHashMap<>();
        List<RetrievedChunk> result = new ArrayList<>(want);
        for (RetrievedChunk chunk : candidates) {
            Set<Long> visible = visibleCache.computeIfAbsent(chunk.sourceType(),
                    key -> sourceCatalog.visibleIds(key, idsOf(candidates, key)));
            if (visible.contains(chunk.sourceId())) {
                result.add(chunk);
            }
            if (result.size() >= want) {
                break;
            }
        }
        result.sort(Comparator.comparingDouble(RetrievedChunk::score).reversed());
        return result;
    }

    /** 后台看切片分页 */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<com.example.heritage.ai.entity.AiChunk> chunks(
            BusinessType type, int page, int size) {
        return chunkRepository.findBySourceTypeOrderByIdDesc(type,
                com.example.heritage.common.page.PageRequests.of(page, size));
    }

    @Transactional(readOnly = true)
    public Map<String, Long> stats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        long total = 0;
        for (BusinessType type : BusinessType.values()) {
            long count = chunkRepository.countBySourceType(type);
            stats.put(type.name(), count);
            total += count;
        }
        stats.put("TOTAL", total);
        return stats;
    }

    /** 调过参数的检索次数与耗时不做统计：课程规模下看日志即可，不必为此建表 */
    public int configuredTopK() {
        return properties.getTopK();
    }

    private Set<Long> idsOf(List<RetrievedChunk> chunks, BusinessType type) {
        Set<Long> ids = new HashSet<>();
        for (RetrievedChunk chunk : chunks) {
            if (chunk.sourceType() == type) {
                ids.add(chunk.sourceId());
            }
        }
        return ids;
    }

    private String toJson(Map<String, Object> metadata) {
        try {
            return objectMapper.writeValueAsString(metadata == null ? Map.of() : metadata);
        } catch (Exception error) {
            log.warn("元数据序列化失败，写入空对象", error);
            return "{}";
        }
    }
}
