package com.caesar.task.manager;

import com.caesar.task.Task;

public class QueueOperator {

    private final QueueContext<Task> queueContext = new QueueContext<>(LinkedListQueueStrategy.<Task>getInstance());

    public QueueOperator(){
        this.queueContext.setStrategy(LinkedListQueueStrategy.<Task>getInstance());
    }

    public QueueContext<Task> getQueueContext(){
        return this.queueContext;
    }

}
