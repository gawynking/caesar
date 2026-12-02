package com.caesar.flink.engine;

import com.caesar.engine.Engine;
import com.caesar.enums.EngineEnum;
import com.caesar.factory.EngineFactoryRegistry;
import com.caesar.runner.ExecutionResult;
import com.caesar.runner.params.TaskInfo;
import com.caesar.shell.Invoker;
import com.caesar.shell.ShellTask;
import com.caesar.text.model.ScriptInfo;
import com.caesar.flink.shell.FlinkCommand;

public class FlinkEngine implements Engine {
    @Override
    public ScriptInfo buildCodeScript(TaskInfo task) {
        return new EngineFactoryRegistry().getEngineFactory(EngineEnum.TEXT)
                .createEngine(task.getConfig()).buildCodeScript(task);
    }

    @Override
    public ExecutionResult<ShellTask> execute(TaskInfo task) {
        ScriptInfo info = buildCodeScript(task);
        info.setExecuteUser(task.getSystemUser());
        info.setEnvironment(task.getEnvironment());
        info.setFullTaskName(task.getTaskName());
        try {
            return new Invoker(new FlinkCommand(info)).executeCommand();
        } catch (Exception e) {
            return new ExecutionResult<>(false, "Flink execution failed: " + e.getMessage());
        }
    }
}
