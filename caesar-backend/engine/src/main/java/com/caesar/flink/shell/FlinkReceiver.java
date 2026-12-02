package com.caesar.flink.shell;

import com.caesar.runner.ExecutionResult;
import com.caesar.shell.ShellTask;
import com.caesar.shell.TaskManager;

import java.util.concurrent.ExecutionException;

public class FlinkReceiver {
    private static final TaskManager TASK_MANAGER = new TaskManager();
    private final ShellTask task;
    public FlinkReceiver(ShellTask task) { this.task = task; }
    public ExecutionResult<ShellTask> run() {
        try { return TASK_MANAGER.submitTask(task); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); return new ExecutionResult<>(false, "Flink task interrupted", task); }
        catch (ExecutionException e) { return new ExecutionResult<>(false, "Flink task failed: " + e.getCause(), task); }
    }
    public ExecutionResult<ShellTask> cancel() { return TASK_MANAGER.terminateTask(task.getFullTaskName()); }
}
