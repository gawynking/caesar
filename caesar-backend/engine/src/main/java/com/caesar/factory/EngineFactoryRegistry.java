package com.caesar.factory;

import com.caesar.enums.EngineEnum;
import com.caesar.util.ObjectUtils;

import java.util.HashMap;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

public class EngineFactoryRegistry {

    private final Map<String, EngineFactory> factoryMap = new HashMap<>();

    public EngineFactoryRegistry(){
        this.register();
    }

    public void registerFactory(EngineEnum type, EngineFactory factory) {
        factoryMap.put(type.getEngine(), factory);
    }

    public EngineFactory getEngineFactory(EngineEnum type) {
        if (type == null) {
            throw new IllegalArgumentException("Engine type must not be null");
        }
        EngineFactory factory = factoryMap.get(type.getEngine());
        if (factory == null) {
            throw new IllegalArgumentException("Unsupported engine: " + type.getEngine());
        }
        return factory;
    }

    public Map<String, EngineFactory> getFactories() {
        return Collections.unmodifiableMap(factoryMap);
    }

    public void register(){
        Set<Class<? extends EngineFactory>> factorys = ObjectUtils.findAllSubclasses(EngineFactory.class);
        for(Class<?> factory: factorys){
            try{
                EngineFactory instance = (EngineFactory) factory.getDeclaredConstructor().newInstance();
                this.registerFactory(instance.getEngineEnum(),instance);
            }catch (Exception e){
                throw new IllegalStateException("Unable to register engine factory " + factory.getName(), e);
            }
        }
    }

}
