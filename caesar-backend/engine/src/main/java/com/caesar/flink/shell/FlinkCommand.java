package com.caesar.flink.shell;

import com.caesar.enums.EnvironmentEnum;
import com.caesar.runner.ExecutionResult;
import com.caesar.shell.Command;
import com.caesar.shell.ShellTask;
import com.caesar.text.model.ScriptInfo;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class FlinkCommand extends ShellTask implements Command {
    private final ScriptInfo scriptInfo;
    private final FlinkReceiver receiver;

    public FlinkCommand(ScriptInfo scriptInfo) {
        this.scriptInfo = scriptInfo;
        this.receiver = new FlinkReceiver(this);
    }

    @Override protected List<String> buildCommand() {
        if (scriptInfo == null) throw new IllegalArgumentException("Flink script is required");
        String script = scriptInfo.getEnvironment() == EnvironmentEnum.TEST
                ? scriptInfo.getTestScriptFile() : scriptInfo.getProdScriptFile();
        setId(UUID.randomUUID().toString().replace("-", ""));
        setFullTaskName(scriptInfo.getFullTaskName());
        setStatus(ExecuteStatus.CREATED);
        setCommand(new String[]{"sh", script});
        return Arrays.asList(getCommand());
    }

    @Override public ExecutionResult<ShellTask> execute() { buildCommand(); return receiver.run(); }
    @Override public ExecutionResult<ShellTask> cancel() { return receiver.cancel(); }
}
