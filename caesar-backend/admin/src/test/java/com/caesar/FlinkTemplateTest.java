package com.caesar;

import com.caesar.config.TemplateMapping;
import com.caesar.enums.EngineEnum;
import com.caesar.model.code.TemplateUtils;
import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class FlinkTemplateTest {
    @Test
    void generatedTemplateCanBeParsedAsStreamingSql() throws Exception {
        assertEquals("template/FlinkTemplate.code", TemplateMapping.getTemplatePath(EngineEnum.FLINK));
        byte[] bytes = IOUtils.toByteArray(new ClassPathResource(TemplateMapping.FLINK_TEMPLATE).getInputStream());
        String script = new String(bytes, StandardCharsets.UTF_8)
                .replace("{{username}}", "admin")
                .replace("{{create_time}}", "2026-12-02")
                .replace("{{group_name}}", "default")
                .replace("{{task_name}}", "dwd.test_stream")
                .replace("{{table_name}}", "test_stream")
                .replace("{{engine}}", "Flink");
        TemplateUtils.ExecuteScript parsed = TemplateUtils.transformSqlTemplate(script);
        assertEquals(EngineEnum.FLINK, parsed.getEngine());
        assertEquals("dwd.test_stream", parsed.getTaskName());
        assertEquals("stream", parsed.getEngineParams().get("execution.mode"));
        assertTrue(parsed.getScript().contains("INSERT INTO test_stream"));
    }
}
