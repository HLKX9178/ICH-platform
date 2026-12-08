package com.example.heritage.ai.task;

import com.example.heritage.ai.service.RagService;
import com.example.heritage.ai.support.SourceCatalog;
import com.example.heritage.common.enums.BusinessType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * 知识库增量同步。
 *
 * <p>为什么不用 Spring Event：那需要在项目/资讯/商品等 6 个服务的发布、审核、下架方法里
 * 各插一次事件发布，任何一处漏掉就是"内容更新了但 AI 还是旧答案"的隐性 bug。
 * 这里改成扫 {@code updatedAt}：所有业务表都有审计时间戳，一处逻辑覆盖全部来源，
 * 而且天然容忍漏发事件。</p>
 *
 * <p>代价是最长 60 秒的延迟。对非遗问答场景可以接受 ——
 * 用户不会在内容发布后一秒钟内就问它。</p>
 *
 * <p>首次启动做一次全量重建：库里已有的种子数据不需要人工去点按钮。
 * 注意远程模式下全量重建会产生一批 embedding 调用，密钥按量计费时要留意。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiIndexTask {

    private final RagService ragService;
    private final SourceCatalog sourceCatalog;

    /** 上次扫描到的时间点；启动时置为 epoch，等价于首次全量 */
    private volatile Instant since = Instant.EPOCH;

    @EventListener(ApplicationReadyEvent.class)
    public void indexOnStartup() {
        try {
            int indexed = sync();
            log.info("AI 知识库首次同步完成，重建 {} 块", indexed);
        } catch (Exception error) {
            // 启动阶段失败不能拖垮应用：AI 是增强功能，业务接口必须能起来
            log.warn("AI 知识库首次同步失败，稍后由定时任务重试", error);
        }
    }

    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
    public void syncScheduled() {
        try {
            int indexed = sync();
            if (indexed > 0) {
                log.info("AI 知识库增量同步完成，重建 {} 块", indexed);
            }
        } catch (Exception error) {
            log.warn("AI 知识库增量同步失败，将在下一轮重试", error);
        }
    }

    /**
     * 重建窗口内变动的来源。
     *
     * <p>先取 {@code window} 再扫表：扫描期间的新写入留给下一轮，
     * 否则会漏掉"扫描开始之后、时间戳仍小于 since"的记录。</p>
     */
    private int sync() {
        Instant window = Instant.now();
        boolean full = since.equals(Instant.EPOCH);
        int indexed = 0;

        for (BusinessType type : BusinessType.values()) {
            List<Long> ids = sourceCatalog.allIds(type);
            for (Long id : ids) {
                SourceCatalog.SourceDoc doc = sourceCatalog.load(type, id).orElse(null);
                if (doc == null || (!full && !doc.updatedAt().isAfter(since))) {
                    continue;
                }
                indexed += ragService.indexSource(type, id);
            }
        }
        since = window;
        return indexed;
    }
}
