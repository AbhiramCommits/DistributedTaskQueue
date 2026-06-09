package com.abhiram.taskqueue.producer;

import com.abhiram.taskqueue.model.Job;
import com.abhiram.taskqueue.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskProducer {

    private final RabbitTemplate rabbitTemplate;
    private final JobRepository jobRepository;

    private static final String TASK_EXCHANGE = "task.exchange";

    @Transactional
    public Job submitJob(String jobType, String payload, int priority, String userId) {
        int consumerGroup = Math.abs(userId.hashCode()) % 4;

        Job job = Job.builder()
                .jobType(jobType)
                .payload(payload)
                .status(Job.Status.PENDING)
                .consumerGroup(consumerGroup)
                .priority(priority)
                .build();

        Job saved = jobRepository.save(job);

        String routingKey = "task.group." + consumerGroup;

        rabbitTemplate.convertAndSend(TASK_EXCHANGE, routingKey, saved.getId().toString());

        log.info("Job submitted | jobId={} type={} group={} priority={}",
                saved.getId(), jobType, consumerGroup, priority);

        return saved;
    }
}
