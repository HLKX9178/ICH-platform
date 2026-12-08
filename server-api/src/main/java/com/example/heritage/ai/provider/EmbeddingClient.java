package com.example.heritage.ai.provider;

import java.util.List;

/**
 * 向量化客户端。
 *
 * <p>接口只有两个方法，是为了让"换供应商"和"离线降级"都只换实现类：
 * 迁移里的 {@code vector(1024)} 是硬约束，实现方必须保证输出维度与配置一致。</p>
 */
public interface EmbeddingClient {

    /**
     * 批量向量化。
     *
     * <p>返回顺序必须与入参一致 —— 调用方是按位置配对文本与向量的。</p>
     */
    List<float[]> embed(List<String> texts);

    int dimension();
}
