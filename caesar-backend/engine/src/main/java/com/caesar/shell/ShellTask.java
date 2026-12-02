package com.caesar.shell;


import com.caesar.runner.ExecutionResult;
import com.caesar.task.Task;
import com.caesar.util.StringUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public abstract class ShellTask extends Task implements Command{

    private static final Logger logger = Logger.getLogger(ShellTask.class.getName());

    protected String SEP = File.separator;

    protected String executeUser;

    @Override
    public List<String> getCommandList(){
        ArrayList<String> commandList = new ArrayList<>();
        String[] commands = getCommand();
        for(String command:commands){
            if(null != command && !"".equals(command.replaceAll("\\s",""))){
                commandList.add(command);
            }
        }
        return commandList;
    }

    protected List<String> buildCommand(){
        throw new RuntimeException();
    }

    @Override
    public ExecutionResult<ShellTask> run() throws Exception {

        String[] commands = this.getCommand();
        logger.info(String.format("任务 %s 执行命令: %s",this.getFullTaskName(),String.join(" ",commands)));

        StringBuilder executionLog = new StringBuilder();
        try {
            ProcessBuilder processBuilder = new ProcessBuilder(commands);
            Map<String, String> environment = processBuilder.environment();

            Process process = processBuilder.start();
            this.setProcess(process);
            this.setStatus(ExecuteStatus.RUNNING);

            StringBuilder output = new StringBuilder();
            StringBuilder errorOutput = new StringBuilder();
            ExecutorService streams = Executors.newFixedThreadPool(2);
            streams.submit(() -> readStream(process.getInputStream(), output, executionLog, "STDOUT"));
            streams.submit(() -> readStream(process.getErrorStream(), errorOutput, executionLog, "STDERR"));
            boolean finished = process.waitFor(30, TimeUnit.MINUTES);
            if (!finished) {
                process.destroyForcibly();
                this.setStatus(ExecuteStatus.TIMEOUT);
                this.setOutput("Task timed out after 30 minutes.");
            } else if (process.exitValue() == 0) {
                this.setStatus(ExecuteStatus.SUCCESS);
                this.setOutput(output.toString());
            } else {
                this.setStatus(ExecuteStatus.FAILED);
                this.setOutput("Error executing task:\n" + errorOutput.toString());
            }
            streams.shutdown();
            streams.awaitTermination(5, TimeUnit.SECONDS);

        } catch (Exception e) {
            this.setStatus(ExecuteStatus.FAILED);
            this.setOutput("Error executing task: " + e.getMessage());
            executionLog.append("[EXCEPTION] ").append(e.getMessage()).append("\n");
            e.printStackTrace();
        }

        // 将执行日志一并返回
        this.setExecutionLog(executionLog.toString());
        ExecutionResult<ShellTask> result = new ExecutionResult<>(this.getStatus() != null && this.getStatus().isSuccess(),
                this.getOutput(), this);
        return result;
    }

    private void readStream(java.io.InputStream stream, StringBuilder output,
                            StringBuilder log, String channel) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                logger.info(line);
                synchronized (output) { output.append(line).append("\n"); }
                synchronized (log) { log.append("[").append(channel).append("] ").append(line).append("\n"); }
            }
        } catch (IOException e) {
            synchronized (log) { log.append("[").append(channel).append("] stream error: ").append(e.getMessage()).append("\n"); }
        }
    }


    protected List<String> getJobPrefix() {
        ArrayList<String> commands = new ArrayList<>();
        String loginUser = getOSLoginUser();
        if (StringUtils.isEmpty(loginUser)) {
            return commands;
        }
        if(StringUtils.isEmpty(executeUser)){
            return commands;
        }
        if(!loginUser.equals(executeUser.toLowerCase())){
            commands.add("sudo");
            commands.add("-s");
            commands.add("-E");
            commands.add("-u");
            commands.add(executeUser);
            return commands;
        }
        return commands;
    }


    private String getOSLoginUser(){
        String loginUser = null;
        String osName = System.getProperty("os.name").toLowerCase();
        if(osName.indexOf("linux")>0){
            try {
                String command = "whoami";
                Process process = Runtime.getRuntime().exec(command);
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                loginUser = reader.readLine();
                reader.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return loginUser;
    }


}
