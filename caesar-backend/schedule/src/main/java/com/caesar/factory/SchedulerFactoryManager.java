package com.caesar.factory;

import com.caesar.enums.SchedulerEnum;
import com.caesar.util.ObjectUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class SchedulerFactoryManager {


    private final Map<String, SchedulerFactory> factoryMap = new HashMap<>();

    public SchedulerFactoryManager(){
        this.register();
    }

    public void registerFactory(SchedulerEnum type, SchedulerFactory factory) {
        factoryMap.put(type.getKey(), factory);
    }

    public SchedulerFactory getEngineFactory(SchedulerEnum type) {
        if (type == null) throw new IllegalArgumentException("Scheduler type must not be null");
        SchedulerFactory factory = factoryMap.get(type.getKey());
        if (factory == null) throw new IllegalArgumentException("Unsupported scheduler: " + type.getKey());
        return factory;
    }

    public void register(){
        Set<Class<? extends SchedulerFactory>> factorys = ObjectUtils.findAllSubclasses(SchedulerFactory.class);
        for(Class<?> factory: factorys){
            try{
                SchedulerFactory instance = (SchedulerFactory) factory.getDeclaredConstructor().newInstance();
                this.registerFactory(instance.getSchedulerType(),instance);
            }catch (Exception e){
                throw new IllegalStateException("Unable to register scheduler factory " + factory.getName(), e);
            }
        }
    }


}
