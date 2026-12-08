package com.example.heritage.ai.support;

/**
 * 向量与 pgvector 文本格式互转。
 *
 * <p>pgvector 的文本输入格式是 {@code [0.1,0.2,...]}。走文本而不是二进制，
 * 是因为 native SQL 里一句 {@code cast(? as vector)} 就能用，
 * 不需要引 JDBC 扩展，也不用为不同驱动各写一套绑定。</p>
 *
 * <p>保留 6 位小数：bge-m3 的量级下这已经远超余弦相似度的有效精度，
 * 再多位只会让 SQL 变长。</p>
 */
public final class Vectors {

    private Vectors() {
    }

    public static String toPg(float[] vector) {
        StringBuilder builder = new StringBuilder(vector.length * 9 + 2);
        builder.append('[');
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(String.format(java.util.Locale.ROOT, "%.6f", vector[i]));
        }
        builder.append(']');
        return builder.toString();
    }
}
