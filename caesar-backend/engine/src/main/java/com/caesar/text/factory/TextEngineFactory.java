package com.caesar.text.factory;

import com.caesar.constant.EngineConfig;
import com.caesar.constant.EngineConstant;
import com.caesar.engine.Engine;
import com.caesar.enums.EngineEnum;
import com.caesar.factory.EngineFactory;
import com.caesar.factory.EngineFactoryType;
import com.caesar.text.engine.TextEngine;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class TextEngineFactory extends EngineFactoryType implements EngineFactory {

    public TextEngineFactory(){
        this.setEngineEnum();
    }

    @Override
    public Engine createEngine(Map<String, String> config) {
        Map<String, ?> textConfig = EngineConfig.getMap("text");
        Map<String, ?> environment = EngineConfig.getMap("environment");
        String fileSystem = value(textConfig, EngineConstant.FILE_SYSTEM, "file");
        String codeDir = value(textConfig, EngineConstant.CODE_DIR, "./runtime");
        String clusters = value(environment, EngineConstant.SCHEDULER_CLUSTER, "localhost");
        List<String> schedulerCluster = Arrays.asList(clusters.split(","));
        return new TextEngine(fileSystem,codeDir,schedulerCluster);
    }

    private String value(Map<String, ?> config, String key, String fallback) {
        if (config == null || config.get(key) == null) return fallback;
        return String.valueOf(config.get(key));
    }

    @Override
    public EngineEnum getEngineEnum() {
        return engineEnum;
    }

    @Override
    public void setEngineEnum() {
        engineEnum = EngineEnum.TEXT;
    }

}
