package com.caesar.constant;


import java.util.Map;
import java.util.Collections;

public class EngineConfig {

    private static volatile Map<String, ?> configMap = Collections.emptyMap();

    public static void setConfigMap(Map<String,?> config){
        configMap = config == null ? Collections.emptyMap() : Collections.unmodifiableMap(config);
    }

    public static Map<String, ?> getConfigMap(){
        return configMap;
    }

    public static Map<String, ?> getEngineProperties() {
        return configMap;
    }

    public static Map<String, ?> getMap(String key) {
        Map<String, ?> scheduleProps = getEngineProperties();
        if (scheduleProps != null && scheduleProps.containsKey(key)) {
            Object value = scheduleProps.get(key);
            return value instanceof Map ? (Map<String, ?>) value : null;
        }
        return null;
    }

    public static String getString(String key) {
        Map<String, ?> scheduleProps = getEngineProperties();
        if (scheduleProps != null && scheduleProps.containsKey(key)) {
            Object value = scheduleProps.get(key);
            return value == null ? null : String.valueOf(value);
        }
        return null;
    }

    public static Integer getInteger(String key) {
        Map<String, ?> scheduleProps = getEngineProperties();
        if (scheduleProps != null && scheduleProps.containsKey(key)) {
            Object value = scheduleProps.get(key);
            return value instanceof Number ? ((Number) value).intValue() : 0;
        }
        return 0;
    }

    public static Boolean getBoolean(String key) {
        Map<String, ?> scheduleProps = getEngineProperties();
        if (scheduleProps != null && scheduleProps.containsKey(key)) {
            Object value = scheduleProps.get(key);
            return value instanceof Boolean ? (Boolean) value : Boolean.parseBoolean(String.valueOf(value));
        }
        return false;
    }

    public static Long getLong(String key) {
        Map<String, ?> scheduleProps = getEngineProperties();
        if (scheduleProps != null && scheduleProps.containsKey(key)) {
            Object value = scheduleProps.get(key);
            return value instanceof Number ? ((Number) value).longValue() : 0L;
        }
        return 0L;
    }

}
