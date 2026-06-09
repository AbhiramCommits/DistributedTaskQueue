package com.abhiram.taskqueue.producer;

import com.abhiram.taskqueue.model.Job;
import com.abhiram.taskqueue.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskProducerTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private JobRepository jobRepository;

    @InjectMocks
    private TaskProducer taskProducer;

    private static Job assignId(Job job) {
        job.setId(UUID.randomUUID());
        return job;
    }

    @Test
    void submitJob_shouldPersistJobWithPendingStatus() {
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> assignId(inv.getArgument(0)));

        Job result = taskProducer.submitJob("EMAIL_NOTIFICATION", "{\"to\":\"a@b.com\"}", 1, "user123");

        ArgumentCaptor<Job> jobCaptor = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(jobCaptor.capture());
        Job savedJob = jobCaptor.getValue();

        assertThat(savedJob.getStatus()).isEqualTo(Job.Status.PENDING);
        assertThat(savedJob.getJobType()).isEqualTo("EMAIL_NOTIFICATION");
        assertThat(savedJob.getPayload()).isEqualTo("{\"to\":\"a@b.com\"}");
        assertThat(savedJob.getPriority()).isEqualTo(1);
        assertThat(savedJob.getConsumerGroup()).isBetween(0, 3);
    }

    @Test
    void submitJob_shouldPublishToCorrectRoutingKey() {
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> assignId(inv.getArgument(0)));

        Job result = taskProducer.submitJob("REPORT", "{}", 2, "userXYZ");

        int expectedGroup = Math.abs("userXYZ".hashCode()) % 4;
        String expectedRoutingKey = "task.group." + expectedGroup;

        verify(rabbitTemplate).convertAndSend(
                eq("task.exchange"),
                eq(expectedRoutingKey),
                eq(result.getId().toString()));
    }

    @Test
    void submitJob_sameUser_getsSameGroup() {
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> assignId(inv.getArgument(0)));

        Job job1 = taskProducer.submitJob("A", "{}", 1, "user42");
        Job job2 = taskProducer.submitJob("B", "{}", 1, "user42");

        assertThat(job1.getConsumerGroup()).isEqualTo(job2.getConsumerGroup());
    }
}
