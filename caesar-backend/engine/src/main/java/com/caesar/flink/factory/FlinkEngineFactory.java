package com.caesar.flink.factory;

import com.caesar.engine.Engine;
import com.caesar.enums.EngineEnum;
import com.caesar.factory.EngineFactory;
import com.caesar.factory.EngineFactoryType;
import com.caesar.flink.engine.FlinkEngine;

import java.util.Map;

public class FlinkEngineFactory extends EngineFactoryType implements EngineFactory {
    public FlinkEngineFactory() { setEngineEnum(); }
    @Override public Engine createEngine(Map<String, String> config) { return new FlinkEngine(); }
    @Override public EngineEnum getEngineEnum() { return engineEnum; }
    @Override public void setEngineEnum() { engineEnum = EngineEnum.FLINK; }
}
