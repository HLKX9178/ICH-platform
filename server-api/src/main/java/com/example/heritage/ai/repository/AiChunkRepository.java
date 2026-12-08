package com.example.heritage.ai.repository;

import com.example.heritage.ai.entity.AiChunk;
import com.example.heritage.common.enums.BusinessType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * 知识切片。
 *
 * <p>写入与检索都必须用 native：向量列在实体里没有映射，
 * 写入要显式 {@code cast(? as vector)}，检索要用 pgvector 的 {@code <=>} 余弦距离运算符。
 * 这两件事 JPQL 表达不了，也不该硬塞进 Criteria。</p>
 */
public interface AiChunkRepository extends JpaRepository<AiChunk, Long> {

    @Modifying
    @Query(value = "delete from ai_chunk where source_type = :sourceType and source_id = :sourceId",
            nativeQuery = true)
    int deleteBySource(@Param("sourceType") String sourceType, @Param("sourceId") Long sourceId);

    @Modifying
    @Query(value = """
            insert into ai_chunk (source_type, source_id, chunk_index, title, content, embedding, metadata,
                                  created_at, updated_at)
            values (:sourceType, :sourceId, :chunkIndex, :title, :content,
                    cast(:embedding as vector), cast(:metadata as jsonb), now(), now())
            """, nativeQuery = true)
    void insertChunk(@Param("sourceType") String sourceType,
                     @Param("sourceId") Long sourceId,
                     @Param("chunkIndex") Integer chunkIndex,
                     @Param("title") String title,
                     @Param("content") String content,
                     @Param("embedding") String embedding,
                     @Param("metadata") String metadata);

    /**
     * 向量检索。
     *
     * <p>{@code <=>} 是余弦距离（0 最近），所以相似度写成 {@code 1 - 距离}，
     * 前端与 prompt 里展示的都是"相似度越大越相关"。</p>
     *
     * <p>SQL 里直接带排序与 limit，不在内存里排：HNSW 索引只有配合 order by 才生效，
     * 拿回全表再排等于把索引白建了。</p>
     */
    @Query(value = """
            select id, source_type, source_id, title, content,
                   1 - (embedding <=> cast(:embedding as vector)) as score
            from ai_chunk
            where source_type in (:sourceTypes)
            order by embedding <=> cast(:embedding as vector)
            limit :limit
            """, nativeQuery = true)
    List<Object[]> search(@Param("embedding") String embedding,
                          @Param("sourceTypes") Collection<String> sourceTypes,
                          @Param("limit") int limit);

    /**
     * 标题命中：问题原文里直接出现了某个标题（如问「苏绣的工艺特点」而库里正好有「苏绣」）。
     *
     * <p>为什么需要它：离线模式用字符哈希代替向量，相似度只反映"字面上有多像"，
     * 实体名被稀释后经常排到垃圾结果后面。标题命中是确定性信号，
     * 用它先把这一步兜住，剩下的位置再交给向量。</p>
     *
     * <p>中文没有空格，用 {@code strpos(问题, 标题)} 而不是分词匹配：
     * 标题本身就是完整的实体名，包含关系足够准确，也不需要引分词器。</p>
     */
    @Query(value = """
            select id, source_type, source_id, title, content
            from ai_chunk
            where source_type in (:sourceTypes)
              and length(btrim(title)) >= 2
              and strpos(:query, btrim(title)) > 0
            order by length(btrim(title)) desc, id desc
            limit :limit
            """, nativeQuery = true)
    List<Object[]> searchByTitleInQuery(@Param("query") String query,
                                        @Param("sourceTypes") Collection<String> sourceTypes,
                                        @Param("limit") int limit);

    long countBySourceType(BusinessType sourceType);

    long countBySourceTypeAndSourceId(BusinessType sourceType, Long sourceId);

    /** 后台看切片：刻意不取 embedding，避免把 1024 维数组传回前端 */
    Page<AiChunk> findBySourceTypeOrderByIdDesc(BusinessType sourceType, Pageable pageable);
}
