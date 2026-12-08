package com.example.heritage.ai.support;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 语义切块。
 *
 * <p>规则：按 500 字切、相邻块重叠 80 字、尽量断在句末标点。
 * 重叠是为了不让答案正好落在切口上 —— 一句话被劈成两半时，
 * 两块的向量都只能表达半句话的意思，检索时谁也命中不了。</p>
 *
 * <p>入库前先把富文本转成纯文本：{@code <p>} 这类标签对向量没有意义，
 * 反而会稀释关键词权重。</p>
 */
public final class Chunker {

    private static final int MAX_CHARS = 500;
    private static final int OVERLAP_CHARS = 80;
    private static final int BREAK_WINDOW = 120;

    private static final Pattern TAG = Pattern.compile("<[^>]+>");
    private static final Pattern BLANK = Pattern.compile("[\\s\\u00a0]+");

    private Chunker() {
    }

    /**
     * 把一条来源切成若干块。
     *
     * @param title 来源标题，为空时不加前缀
     * @param body  正文（允许是富文本）
     */
    public static List<String> split(String title, String body) {
        String plain = plainText(body);
        if (plain.isEmpty()) {
            return List.of();
        }

        String prefix = title == null || title.isBlank() ? "" : "《" + title.trim() + "》";
        Map<Integer, String> chunks = new LinkedHashMap<>();

        int index = 0;
        int start = 0;
        while (start < plain.length()) {
            int end = Math.min(start + MAX_CHARS, plain.length());
            if (end < plain.length()) {
                int cut = findBreak(plain, start, end);
                if (cut > start) {
                    end = cut;
                }
            }
            String piece = plain.substring(start, end).trim();
            if (!piece.isEmpty()) {
                chunks.put(index++, (prefix.isEmpty() ? "" : prefix) + piece);
            }
            if (end >= plain.length()) {
                break;
            }
            // 下一块从"当前位置往回退 80 字"开始，形成重叠
            int next = Math.max(end - OVERLAP_CHARS, start + 1);
            start = next;
        }
        return List.copyOf(chunks.values());
    }

    /** 富文本转纯文本：去标签、还原常见实体、压缩空白 */
    public static String plainText(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        String text = TAG.matcher(body).replaceAll(" ");
        text = text.replace("&nbsp;", " ")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&")
                .replace("&quot;", "\"");
        return BLANK.matcher(text).replaceAll(" ").trim();
    }

    /**
     * 在窗口内找最靠后的句末标点；找不到就硬切。
     *
     * <p>只在最后 120 字里找，避免为了凑一个句号把块切得过短。</p>
     */
    private static int findBreak(String text, int start, int end) {
        int from = Math.max(start, end - BREAK_WINDOW);
        for (int i = end - 1; i >= from; i--) {
            char ch = text.charAt(i);
            if (ch == '。' || ch == '！' || ch == '？' || ch == '；' || ch == '\n' || ch == '.') {
                return i + 1;
            }
        }
        return -1;
    }
}
