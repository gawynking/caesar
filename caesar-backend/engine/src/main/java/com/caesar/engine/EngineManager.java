package com.caesar.engine;

import com.caesar.factory.EngineFactory;
import com.caesar.factory.EngineFactoryRegistry;
import com.caesar.runner.ExecutionResult;
import com.caesar.runner.params.TaskInfo;
import com.caesar.shell.ShellTask;


public class EngineManager {

    private static EngineFactoryRegistry registry;

    static {
        registry = new EngineFactoryRegistry();
    }

    public EngineManager() {
    }


    public ExecutionResult<ShellTask> execute(TaskInfo task) {
        if (task == null || task.getEngine() == null) {
            return new ExecutionResult<>(false, "Task and engine are required.");
        }
        if (!task.getEngine().isSupportedForExecution()) {
            return new ExecutionResult<>(false, "Execution engine is not supported: " + task.getEngine().getEngine());
        }
        EngineFactory factory = registry.getEngineFactory(task.getEngine());
        Engine engine = factory.createEngine(task.getConfig());
        if (engine == null) {
            throw new IllegalArgumentException("No engine found for type: " + task.getEngine().getEngine());
        }
        return engine.execute(task);
    }

}
