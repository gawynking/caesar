package com.caesar.util;

import com.caesar.model.code.func.Functions;

/**
 * Resolves display examples for built-in task parameters using the same
 * backend functions used by task execution.
 */
public final class TaskParameterExampleProvider {

    private TaskParameterExampleProvider() {
    }

    public static String resolve(String expression) {
        if (expression == null) return "";
        switch (expression) {
            case "getDt":
                return Functions.getDt();
            case "getEtlDate":
                return Functions.getEtlDate();
            case "getStartDate":
                return Functions.getStartDate();
            case "getEndDate":
                return Functions.getEndDate();
            default:
                return "";
        }
    }
}
