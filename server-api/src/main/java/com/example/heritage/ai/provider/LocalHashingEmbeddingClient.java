package com.example.heritage.ai.provider;

import com.example.heritage.config.AiProperties;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 离线向量化：字符二元组哈希（feature hashing）。
 *
 * <p>为什么需要它：没有模型密钥时，RAG 链路仍然要能跑通、能演示、能被测试。
 * 这类场景直接报"AI 不可用"会让整个模块无法验收。</p>
 *
 * <p>质量说明（必须写清楚，免得被误当成 bge-m3）：它只看字面重合，
 * 不理解语义，"刺绣"与"绣品"不算相似。因此离线模式的回答是<b>抽取式</b>的，
 * 不做归纳改写；命中率为演示级别，不代表真实 RAG 效果。</p>
 *
 * <p>中文不做分词：按二元组切分不需要词典，对中文短查询的召回明显好于按空格切分
 * （中文句子没有空格）。单字另给半权，避免"绣"这种单字查询零命中。</p>
 */
@RequiredArgsConstructor
public class LocalHashingEmbeddingClient implements EmbeddingClient {

    private final AiProperties properties;

    @Override
    public List<float[]> embed(List<String> texts) {
        List<float[]> vectors = new ArrayList<>(texts.size());
        for (String text : texts) {
            vectors.add(embedOne(text == null ? "" : text));
        }
        return vectors;
    }

    @Override
    public int dimension() {
        return properties.getEmbedding().getDimension();
    }

    private float[] embedOne(String text) {
        int dimension = dimension();
        float[] vector = new float[dimension];

        String normalized = text.replaceAll("\\s+", "");
        for (int i = 0; i < normalized.length(); i++) {
            char single = normalized.charAt(i);
            vector[Math.floorMod(hash(single), dimension)] += 0.5f;
            if (i + 1 < normalized.length()) {
                int bigram = single * 31 + normalized.charAt(i + 1);
                vector[Math.floorMod(hash(bigram), dimension)] += 1.0f;
            }
        }

        double norm = 0;
        for (float value : vector) {
            norm += value * value;
        }
        if (norm > 0) {
            float scale = (float) (1.0 / Math.sqrt(norm));
            for (int i = 0; i < dimension; i++) {
                vector[i] *= scale;
            }
        }
        return vector;
    }

    private int hash(int value) {
        // 与 String.hashCode 同族的混合，避免短文本哈希过于集中
        int mixed = value * 0x9E3779B1;
        return mixed ^ (mixed >>> 16);
    }
}
