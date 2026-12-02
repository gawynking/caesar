package com.caesar;

import com.caesar.util.TaskParameterExampleProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskParameterExampleProviderTest {

    @Test
    void resolvesExamplesUsingBackendParameterFunctions() {
        assertTrue(TaskParameterExampleProvider.resolve("getDt").matches("\\d{8}"));
        assertTrue(TaskParameterExampleProvider.resolve("getEtlDate").matches("\\d{4}-\\d{2}-\\d{2}"));
        assertTrue(TaskParameterExampleProvider.resolve("getStartDate").matches("\\d{4}-\\d{2}-\\d{2}"));
        assertTrue(TaskParameterExampleProvider.resolve("getEndDate").matches("\\d{4}-\\d{2}-\\d{2}"));
    }

    @Test
    void returnsNoFabricatedExampleForUnknownExpressions() {
        assertEquals("", TaskParameterExampleProvider.resolve("unknownExpression"));
        assertEquals("", TaskParameterExampleProvider.resolve(null));
    }
}
