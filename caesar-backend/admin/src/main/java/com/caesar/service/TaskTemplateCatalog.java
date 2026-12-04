package com.caesar.service;

import com.caesar.config.TemplateMapping;
import com.caesar.enums.EngineEnum;
import com.caesar.model.code.TemplateAssembler;
import com.caesar.model.code.TemplateUtils;
import com.caesar.model.code.model.dto.TaskTemplateDto;
import org.apache.commons.io.IOUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TaskTemplateCatalog {
    private static final List<EngineEnum> ENGINES = Arrays.asList(
            EngineEnum.HIVE, EngineEnum.SPARK, EngineEnum.FLINK, EngineEnum.DORIS, EngineEnum.MYSQL);
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([^}]+?)\\s*\\}\\}");

    public List<Map<String, Object>> list() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (EngineEnum engine : ENGINES) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("engine", engine.getTag());
            item.put("templateType", engine.getEngine() + "Template");
            item.put("script", load(engine));
            items.add(item);
        }
        return items;
    }

    public String load(int engineId) {
        for (EngineEnum engine : ENGINES) if (engine.getTag() == engineId) return load(engine);
        throw new IllegalArgumentException("请选择 resources/template 中支持的模板类型");
    }

    private String load(EngineEnum engine) {
        try (InputStream input = new ClassPathResource(TemplateMapping.getTemplatePath(engine)).getInputStream()) {
            return IOUtils.toString(input, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("读取资源模板失败: " + engine.getEngine(), e);
        }
    }

    public void validate(int engineId, String script) {
        String source = normalized(load(engineId));
        String candidate = normalized(script);
        int firstSection = source.indexOf("### Part One ");
        if (firstSection < 0 || !candidate.startsWith(source.substring(0, firstSection)))
            throw new IllegalArgumentException("任务描述和资源模板的固定格式不一致");

        List<String> expectedHeadings = headings(source);
        if (!headings(candidate).equals(expectedHeadings))
            throw new IllegalArgumentException("必须保留资源模板中的章节和参数分区，且顺序不能改变");
        if (count(candidate, "set caesar.system_user = root;") != 1)
            throw new IllegalArgumentException("必须保留资源模板中的系统参数");
        if (engineId == EngineEnum.FLINK.getTag() && count(candidate, "set execution.mode = stream;") != 1)
            throw new IllegalArgumentException("Flink 模板必须保留流式执行模式");

        Set<String> allowed = placeholders(source);
        if (!allowed.containsAll(placeholders(candidate)))
            throw new IllegalArgumentException("模板包含资源文件未定义的占位符");
        if (!placeholders(candidate).containsAll(allowed))
            throw new IllegalArgumentException("模板缺少资源文件要求的占位符");
        if (count(candidate, "{{") != count(candidate, "}}") || count(candidate, "{{") != placeholderCount(candidate))
            throw new IllegalArgumentException("模板占位符格式不完整");

        TaskTemplateDto values = new TaskTemplateDto();
        values.setUsername("template_user");
        values.setCreateTime("2026-12-04 00:00:00");
        values.setGroupName("template_group");
        values.setTaskName("test.template_table");
        values.setTableName("template_table");
        values.setEngine(EngineEnum.fromTag(engineId).getEngine());
        try {
            TemplateUtils.ExecuteScript parsed = TemplateUtils.transformSqlTemplate(
                    TemplateAssembler.taskTemplateAssembler(candidate, values));
            if (parsed.getEngine() != EngineEnum.fromTag(engineId))
                throw new IllegalArgumentException("模板中的执行引擎与所选模板类型不一致");
            if (!parsed.getSystemParams().containsKey("caesar.system_user"))
                throw new IllegalArgumentException("模板缺少有效的系统参数");
            if (engineId == EngineEnum.FLINK.getTag() && !"stream".equals(parsed.getEngineParams().get("execution.mode")))
                throw new IllegalArgumentException("Flink 模板必须使用流式执行模式");
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("模板无法按资源文件的格式解析，请检查参数和章节内容", e);
        }
    }

    private static String normalized(String value) {
        return value.replace("\r\n", "\n").replace('\r', '\n');
    }

    private static List<String> headings(String script) {
        List<String> result = new ArrayList<>();
        for (String line : script.split("\n")) {
            String value = line.trim();
            if (value.startsWith("### ") || value.startsWith("## ")) result.add(value);
        }
        return result;
    }

    private static int count(String text, String part) {
        int count = 0;
        for (int offset = text.indexOf(part); offset >= 0; offset = text.indexOf(part, offset + part.length())) count++;
        return count;
    }

    private static Set<String> placeholders(String text) {
        Set<String> names = new HashSet<>();
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) names.add(matcher.group(1));
        return names;
    }

    private static int placeholderCount(String text) {
        int count = 0;
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) count++;
        return count;
    }
}
