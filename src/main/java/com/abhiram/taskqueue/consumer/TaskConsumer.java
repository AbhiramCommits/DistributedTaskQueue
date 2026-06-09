package com.abhiram.taskqueue.consumer;

import com.abhiram.taskqueue.model.Job;
import com.abhiram.taskqueue.repository.JobRepository;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.annotation.RabbitListeners;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskConsumer {

    private final JobRepository jobRepository;

    @RabbitListeners({
            @RabbitListener(queues = "task.queue.0"),
            @RabbitListener(queues = "task.queue.1"),
            @RabbitListener(queues = "task.queue.2"),
            @RabbitListener(queues = "task.queue.3")
    })
    public void handleTask(String jobIdStr, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag,
                           @Header(AmqpHeaders.CONSUMER_QUEUE) String queue) throws IOException {
        int group = extractGroup(queue);
        Instant start = Instant.now();

        UUID jobId = UUID.fromString(jobIdStr);
        Optional<Job> optJob = jobRepository.findById(jobId);

        if (optJob.isEmpty()) {
            log.warn("Job not found in database | jobId={} group={}", jobId, group);
            channel.basicAck(deliveryTag, false);
            return;
        }

        Job job = optJob.get();
        log.info("Processing job | jobId={} group={} type={}", jobId, group, job.getJobType());

        job.setStatus(Job.Status.IN_PROGRESS);
        job.setStartedAt(Instant.now());
        jobRepository.save(job);

        boolean success = simulateWork();

        Duration duration = Duration.between(start, Instant.now());

        if (success) {
            job.setStatus(Job.Status.COMPLETED);
            job.setCompletedAt(Instant.now());
            jobRepository.save(job);
            channel.basicAck(deliveryTag, false);
            log.info("Job completed | jobId={} group={} duration={}ms",
                    jobId, group, duration.toMillis());
        } else {
            job.setRetryCount(job.getRetryCount() + 1);

            if (job.getRetryCount() >= job.getMaxRetries()) {
                job.setStatus(Job.Status.DEAD_LETTER);
                job.setCompletedAt(Instant.now());
                jobRepository.save(job);
                channel.basicNack(deliveryTag, false, false);
                log.warn("Job dead-lettered | jobId={} group={} retryCount={} duration={}ms",
                        jobId, group, job.getRetryCount(), duration.toMillis());
            } else {
                job.setStatus(Job.Status.FAILED);
                jobRepository.save(job);
                channel.basicNack(deliveryTag, false, true);
                log.warn("Job failed, will retry | jobId={} group={} retryCount={}/{} duration={}ms",
                        jobId, group, job.getRetryCount(), job.getMaxRetries(), duration.toMillis());
            }
        }
    }

    private boolean simulateWork() {
        try {
            long sleepMs = ThreadLocalRandom.current().nextLong(200, 801);
            Thread.sleep(sleepMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
        return ThreadLocalRandom.current().nextDouble() < 0.70;
    }

    private int extractGroup(String queue) {
        char last = queue.charAt(queue.length() - 1);
        return Character.getNumericValue(last);
    }
}
