package com.caesar.shell;

import com.caesar.runner.ExecutionResult;
import com.caesar.task.Task;
import junit.framework.TestCase;

import java.util.Arrays;
import java.util.List;

public class ShellTaskTest extends TestCase {

    public void testReportsProcessExitCodeAndCapturesBothStreams() throws Exception {
        TestShellTask task = new TestShellTask("shell-test");
        task.setCommand(new String[]{"sh", "-c", "echo out; echo err >&2; exit 3"});

        ExecutionResult<ShellTask> result = task.run();

        assertFalse(result.isSuccess());
        assertEquals(Task.ExecuteStatus.FAILED, task.getStatus());
        assertTrue(task.getExecutionLog().contains("[STDOUT] out"));
        assertTrue(task.getExecutionLog().contains("[STDERR] err"));
    }

    public void testPartitionsQuotedCommandArguments() {
        assertEquals(Arrays.asList("sh", "-c", "echo hello world"),
                Arrays.asList(com.caesar.task.Task.partitionCommandLine("sh -c 'echo hello world'")));
    }

    private static class TestShellTask extends ShellTask {
        TestShellTask(String name) { setFullTaskName(name); }
        @Override public ExecutionResult<ShellTask> execute() { return null; }
        @Override public ExecutionResult<ShellTask> cancel() { return null; }
        @Override public List<String> getCommandList() { return Arrays.asList(getCommand()); }
    }
}
