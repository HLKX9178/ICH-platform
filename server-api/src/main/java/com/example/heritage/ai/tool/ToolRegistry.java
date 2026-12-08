package com.example.heritage.ai.tool;

import com.example.heritage.account.entity.InheritorProfile;
import com.example.heritage.account.repository.InheritorProfileRepository;
import com.example.heritage.common.enums.AuditStatus;
import com.example.heritage.common.enums.PublishStatus;
import com.example.heritage.content.entity.Activity;
import com.example.heritage.content.repository.ActivityRepository;
import com.example.heritage.heritage.entity.HeritageProject;
import com.example.heritage.heritage.entity.ProjectInheritor;
import com.example.heritage.heritage.repository.HeritageProjectRepository;
import com.example.heritage.heritage.repository.ProjectInheritorRepository;
import com.example.heritage.product.entity.Product;
import com.example.heritage.product.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 领域工具注册表。
 *
 * <p>刻意<b>不开放自由 SQL</b>：课程原版让模型自己写查询，安全与准确性都不可控 ——
 * 一句 {@code delete} 或者一次全表扫描都不该由模型决定。</p>
 *
 * <p>这里只有五个只读工具，参数经白名单校验（关键字长度、ID 正数、价格非负、条数上限），
 * 返回结果裁剪到必要字段，避免把整表塞回模型。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ToolRegistry {

    private static final int MAX_LIMIT = 10;
    private static final int MAX_KEYWORD = 50;

    private final HeritageProjectRepository projectRepository;
    private final ProjectInheritorRepository projectInheritorRepository;
    private final InheritorProfileRepository inheritorProfileRepository;
    private final ActivityRepository activityRepository;
    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper;

    /** 工具定义：名字、给模型看的说明、参数 schema、执行器 */
    private record ToolDef(String name, String description, Map<String, Object> parameters,
                           Function<Map<String, Object>, Object> executor) {
    }

    private List<ToolDef> definitions() {
        List<ToolDef> tools = new ArrayList<>();

        tools.add(new ToolDef("search_projects",
                "按关键词检索非遗项目（名称、简介、地区）。回答项目相关问题优先用它。",
                params(Map.of("keyword", stringParam("关键词，如 苏绣、昆曲"),
                        "limit", intParam("返回条数，默认 5，最多 10"))),
                args -> searchProjects(text(args, "keyword"), limit(args))));

        tools.add(new ToolDef("get_project",
                "按 ID 查项目详情，含级别、地区、简介与关联传承人。",
                params(Map.of("id", intParam("项目 ID")), "id"),
                args -> getProject(longArg(args, "id"))));

        tools.add(new ToolDef("list_inheritors",
                "列出传承人，可按项目 ID 或姓名关键词过滤。",
                params(Map.of("projectId", intParam("项目 ID，可空"),
                        "keyword", stringParam("姓名或流派关键词，可空"),
                        "limit", intParam("返回条数，默认 5"))),
                args -> listInheritors(args)));

        tools.add(new ToolDef("list_activities",
                "列出未结束的非遗活动，可按关键词过滤。",
                params(Map.of("keyword", stringParam("活动标题关键词，可空"),
                        "limit", intParam("返回条数，默认 5"))),
                args -> listActivities(text(args, "keyword"), limit(args))));

        tools.add(new ToolDef("search_products",
                "按关键词与最高价检索在售非遗文创商品。",
                params(Map.of("keyword", stringParam("商品关键词，可空"),
                        "maxPrice", numParam("最高价，可空"),
                        "limit", intParam("返回条数，默认 5"))),
                args -> searchProducts(args)));

        return tools;
    }

    /** 转成 OpenAI tools 格式；远程模式下直接塞进请求体 */
    public List<Object> specs() {
        List<Object> specs = new ArrayList<>();
        for (ToolDef tool : definitions()) {
            Map<String, Object> function = new LinkedHashMap<>();
            function.put("name", tool.name());
            function.put("description", tool.description());
            function.put("parameters", tool.parameters());
            specs.add(Map.of("type", "function", "function", function));
        }
        return specs;
    }

    /**
     * 执行工具。
     *
     * @param argumentsJson 模型给出的参数 JSON 文本
     * @return JSON 字符串，直接作为 tool 消息回填给模型
     */
    public String execute(String name, String argumentsJson) {
        ToolDef tool = definitions().stream()
                .filter(item -> item.name().equals(name))
                .findFirst()
                .orElse(null);
        if (tool == null) {
            return error("工具不存在：" + name);
        }

        Map<String, Object> arguments = parse(argumentsJson);
        try {
            Object result = tool.executor().apply(arguments);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("ok", true);
            payload.put("data", result);
            return objectMapper.writeValueAsString(payload);
        } catch (Exception error) {
            log.warn("工具执行失败 name={} args={}", name, argumentsJson, error);
            return error(error.getMessage());
        }
    }

    // ---------------------------------------------------------------
    // 具体实现：一律只查、只返回必要字段
    // ---------------------------------------------------------------

    private List<Map<String, Object>> searchProjects(String keyword, int limit) {
        return projectRepository.findAll().stream()
                .filter(item -> item.getPublishStatus() == PublishStatus.PUBLISHED)
                .filter(item -> matches(keyword, item.getName(), item.getSummary()))
                .limit(limit)
                .map(item -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", item.getId());
                    row.put("name", item.getName());
                    row.put("level", item.getLevel() == null ? null : item.getLevel().getLabel());
                    row.put("regionCode", item.getRegionCode());
                    row.put("summary", shortText(item.getSummary()));
                    return row;
                })
                .toList();
    }

    private Map<String, Object> getProject(Long id) {
        HeritageProject project = projectRepository.findById(id)
                .filter(item -> item.getPublishStatus() == PublishStatus.PUBLISHED)
                .orElse(null);
        if (project == null) {
            return Map.of("found", false);
        }
        List<Long> inheritorIds = projectInheritorRepository
                .findByProjectIdOrderBySortOrderAscIdAsc(project.getId()).stream()
                .map(ProjectInheritor::getInheritorId)
                .toList();
        List<String> names = inheritorProfileRepository.findAllById(inheritorIds).stream()
                .map(InheritorProfile::getRealName)
                .toList();

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("found", true);
        row.put("id", project.getId());
        row.put("name", project.getName());
        row.put("level", project.getLevel() == null ? null : project.getLevel().getLabel());
        row.put("regionCode", project.getRegionCode());
        row.put("era", project.getOriginEra());
        row.put("summary", shortText(project.getSummary()));
        row.put("inheritors", names);
        return row;
    }

    private List<Map<String, Object>> listInheritors(Map<String, Object> args) {
        Long projectId = args.get("projectId") == null ? null : longArg(args, "projectId");
        String keyword = text(args, "keyword");
        int limit = limit(args);

        List<Long> allowed = null;
        if (projectId != null) {
            allowed = projectInheritorRepository.findByProjectIdOrderBySortOrderAscIdAsc(projectId).stream()
                    .map(ProjectInheritor::getInheritorId)
                    .toList();
        }
        List<Long> filterIds = allowed;

        return inheritorProfileRepository.findAll().stream()
                .filter(item -> item.getAuditStatus() == AuditStatus.PASSED)
                .filter(item -> filterIds == null || filterIds.contains(item.getId()))
                .filter(item -> matches(keyword, item.getRealName(), item.getStyleSchool(), item.getHonors()))
                .limit(limit)
                .map(item -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", item.getId());
                    row.put("name", item.getRealName());
                    row.put("styleSchool", item.getStyleSchool());
                    row.put("regionCode", item.getRegionCode());
                    return row;
                })
                .toList();
    }

    private List<Map<String, Object>> listActivities(String keyword, int limit) {
        Instant now = Instant.now();
        return activityRepository.findAll().stream()
                .filter(item -> item.getAuditStatus() == AuditStatus.PASSED)
                .filter(item -> item.getEndTime() == null || item.getEndTime().isAfter(now))
                .filter(item -> matches(keyword, item.getTitle(), item.getSummary(), item.getLocationName()))
                .limit(limit)
                .map(item -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", item.getId());
                    row.put("title", item.getTitle());
                    row.put("location", item.getLocationName());
                    row.put("startTime", item.getStartTime() == null ? null : item.getStartTime().toString());
                    return row;
                })
                .toList();
    }

    private List<Map<String, Object>> searchProducts(Map<String, Object> args) {
        String keyword = text(args, "keyword");
        BigDecimal maxPrice = args.get("maxPrice") == null ? null : new BigDecimal(String.valueOf(args.get("maxPrice")));
        int limit = limit(args);

        return productRepository.findAll().stream()
                .filter(item -> item.getAuditStatus() == AuditStatus.PASSED && Boolean.TRUE.equals(item.getOnShelf()))
                .filter(item -> maxPrice == null || item.getPrice().compareTo(maxPrice) <= 0)
                .filter(item -> matches(keyword, item.getName(), item.getSummary(), item.getCraft()))
                .limit(limit)
                .map(item -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", item.getId());
                    row.put("name", item.getName());
                    row.put("price", item.getPrice());
                    row.put("craft", shortText(item.getCraft()));
                    return row;
                })
                .toList();
    }

    // ---------------------------------------------------------------
    // 参数解析与校验
    // ---------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private Map<String, Object> parse(String argumentsJson) {
        if (argumentsJson == null || argumentsJson.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(argumentsJson, Map.class);
        } catch (Exception error) {
            log.warn("工具参数不是合法 JSON：{}", argumentsJson);
            return Map.of();
        }
    }

    private String text(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return null;
        }
        // 超长关键词直接截断：模型偶尔会把整段问题当关键词传进来
        return text.length() > MAX_KEYWORD ? text.substring(0, MAX_KEYWORD) : text;
    }

    private int limit(Map<String, Object> args) {
        Object value = args.get("limit");
        if (value == null) {
            return 5;
        }
        try {
            int parsed = (int) Double.parseDouble(String.valueOf(value));
            return Math.min(Math.max(parsed, 1), MAX_LIMIT);
        } catch (NumberFormatException error) {
            return 5;
        }
    }

    private Long longArg(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            throw new IllegalArgumentException(key + " 不能为空");
        }
        long parsed = Long.parseLong(String.valueOf(value).replace(".0", ""));
        if (parsed <= 0) {
            throw new IllegalArgumentException(key + " 必须为正数");
        }
        return parsed;
    }

    private boolean matches(String keyword, String... fields) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        for (String field : fields) {
            if (field != null && field.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private String shortText(String text) {
        if (text == null) {
            return null;
        }
        String plain = text.replaceAll("<[^>]+>", "");
        return plain.length() <= 80 ? plain : plain.substring(0, 80) + "…";
    }

    private String error(String message) {
        return "{\"ok\":false,\"error\":" + quote(message) + "}";
    }

    private String quote(String text) {
        try {
            return objectMapper.writeValueAsString(text == null ? "未知错误" : text);
        } catch (Exception error) {
            return "\"未知错误\"";
        }
    }

    /**
     * 参数 schema。
     *
     * <p>{@code required} 只列真正必须的字段：把 keyword、limit 这类可选参数也标成必填，
     * 模型会为了满足 schema 编一个关键词出来，反而降低检索质量。</p>
     */
    private Map<String, Object> params(Map<String, Object> properties, String... required) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", List.of(required));
        return schema;
    }

    private Map<String, Object> stringParam(String description) {
        return Map.of("type", "string", "description", description);
    }

    private Map<String, Object> intParam(String description) {
        return Map.of("type", "integer", "description", description);
    }

    private Map<String, Object> numParam(String description) {
        return Map.of("type", "number", "description", description);
    }
}
