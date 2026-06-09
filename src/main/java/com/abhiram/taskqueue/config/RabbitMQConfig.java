package com.abhiram.taskqueue.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitMQConfig {

    private static final String TASK_EXCHANGE = "task.exchange";
    private static final String DEAD_LETTER_EXCHANGE = "task.dlx";
    private static final String TASK_DLQ = "task.dlq";

    @Bean
    public TopicExchange taskExchange() {
        return new TopicExchange(TASK_EXCHANGE);
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(DEAD_LETTER_EXCHANGE);
    }

    @Bean
    public Queue taskQueue0() {
        return buildTaskQueue("task.queue.0");
    }

    @Bean
    public Queue taskQueue1() {
        return buildTaskQueue("task.queue.1");
    }

    @Bean
    public Queue taskQueue2() {
        return buildTaskQueue("task.queue.2");
    }

    @Bean
    public Queue taskQueue3() {
        return buildTaskQueue("task.queue.3");
    }

    @Bean
    public Queue taskDeadLetterQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", TASK_EXCHANGE);
        args.put("x-message-ttl", 60000);
        return QueueBuilder.durable(TASK_DLQ)
                .withArguments(args)
                .build();
    }

    @Bean
    public Binding binding0() {
        return BindingBuilder.bind(taskQueue0()).to(taskExchange()).with("task.group.0");
    }

    @Bean
    public Binding binding1() {
        return BindingBuilder.bind(taskQueue1()).to(taskExchange()).with("task.group.1");
    }

    @Bean
    public Binding binding2() {
        return BindingBuilder.bind(taskQueue2()).to(taskExchange()).with("task.group.2");
    }

    @Bean
    public Binding binding3() {
        return BindingBuilder.bind(taskQueue3()).to(taskExchange()).with("task.group.3");
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(taskDeadLetterQueue()).to(deadLetterExchange()).with("#");
    }

    private Queue buildTaskQueue(String name) {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", DEAD_LETTER_EXCHANGE);
        args.put("x-dead-letter-routing-key", name + ".dlq");
        return QueueBuilder.durable(name)
                .withArguments(args)
                .build();
    }
}
