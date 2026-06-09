package com.abhiram.taskqueue.consumer;

import com.abhiram.taskqueue.model.Job;
import com.abhiram.taskqueue.repository.JobRepository;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskConsumerTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private Channel channel;

    private TaskConsumer consumer;
    private Job job;
    private static final UUID JOB_ID = UUID.fromString("11111111-1111-1111-1111-111111111101");

    @BeforeEach
    void setUp() {
        consumer = spy(new TaskConsumer(jobRepository));
        job = Job.builder()
                .id(JOB_ID)
                .jobType("TEST")
                .payload("{}")
                .status(Job.Status.PENDING)
                .consumerGroup(0)
                .priority(1)
                .retryCount(0)
                .maxRetries(3)
                .build();
    }

    @Test
    void handleTask_success_shouldTransitionToCompletedAndAck() throws IOException {
        doReturn(true).when(consumer).simulateWork();
        when(jobRepository.findById(JOB_ID)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(Job.class))).thenReturn(job);

        consumer.handleTask(JOB_ID.toString(), channel, 1L, "task.queue.0");

        assertThat(job.getStatus()).isEqualTo(Job.Status.COMPLETED);
        assertThat(job.getStartedAt()).isNotNull();
        assertThat(job.getCompletedAt()).isNotNull();
        verify(channel).basicAck(1L, false);
        verify(jobRepository, times(2)).save(any(Job.class));
    }

    @Test
    void handleTask_failure_shouldIncrementRetryAndNackWithRequeue() throws IOException {
        doReturn(false).when(consumer).simulateWork();
        when(jobRepository.findById(JOB_ID)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(Job.class))).thenReturn(job);

        consumer.handleTask(JOB_ID.toString(), channel, 2L, "task.queue.1");

        assertThat(job.getStatus()).isEqualTo(Job.Status.FAILED);
        assertThat(job.getRetryCount()).isEqualTo(1);
        verify(channel).basicNack(2L, false, true);
    }

    @Test
    void handleTask_maxRetriesExceeded_shouldDeadLetterAndNackNoRequeue() throws IOException {
        job.setRetryCount(2);
        job.setMaxRetries(3);
        doReturn(false).when(consumer).simulateWork();
        when(jobRepository.findById(JOB_ID)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(Job.class))).thenReturn(job);

        consumer.handleTask(JOB_ID.toString(), channel, 3L, "task.queue.2");

        assertThat(job.getStatus()).isEqualTo(Job.Status.DEAD_LETTER);
        assertThat(job.getRetryCount()).isEqualTo(3);
        verify(channel).basicNack(3L, false, false);
    }

    @Test
    void handleTask_jobNotFound_shouldAckAndSkip() throws IOException {
        when(jobRepository.findById(JOB_ID)).thenReturn(Optional.empty());

        consumer.handleTask(JOB_ID.toString(), channel, 4L, "task.queue.3");

        verify(channel).basicAck(4L, false);
        verify(jobRepository, never()).save(any());
    }
}
