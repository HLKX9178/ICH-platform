package com.example.heritage.ai.enums;

/**
 * 消息角色。
 *
 * <p>只保留三种：用户输入、助手回答、系统提示。
 * 工具调用结果不单独存成 TOOL 角色 —— 它属于"这一轮怎么答出来的"，
 * 记在助手消息的 {@code toolTrace} 里更省表也更清楚。</p>
 */
public enum AiRole {
    USER,
    ASSISTANT,
    SYSTEM
}
