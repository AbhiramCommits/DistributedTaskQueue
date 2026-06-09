package com.abhiram.taskqueue;

import com.abhiram.taskqueue.model.Job;
import com.abhiram.taskqueue.repository.JobRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Testcontainers
@Tag("integration")
class DistributedTaskQueueIntegrationTest {

    @Container
    static RabbitMQContainer rabbitMQ = new RabbitMQContainer("rabbitmq:3-management");

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("taskqueue_db");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.rabbitmq.host", rabbitMQ::getHost);
        registry.add("spring.rabbitmq.port", rabbitMQ::getAmqpPort);
        registry.add("spring.rabbitmq.username", rabbitMQ::getAdminUsername);
        registry.add("spring.rabbitmq.password", rabbitMQ::getAdminPassword);
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @Autowired
    private com.abhiram.taskqueue.producer.TaskProducer taskProducer;

    @Autowired
    private JobRepository jobRepository;

    @Test
    void submitJobs_shouldProcessAndCompleteMostJobs() {
        for (int i = 0; i < 10; i++) {
            taskProducer.submitJob(
                    "INTEGRATION_TEST",
                    "{\"index\":" + i + "}",
                    i % 3 + 1,
                    "user" + i
            );
        }

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            List<Job> completed = jobRepository.findByStatus(Job.Status.COMPLETED);
            assertThat(completed).hasSizeGreaterThanOrEqualTo(5);
        });

        List<Job> completed = jobRepository.findByStatus(Job.Status.COMPLETED);
        List<Job> deadLetters = jobRepository.findByStatus(Job.Status.DEAD_LETTER);
        int totalResolved = completed.size() + deadLetters.size();

        assertThat(totalResolved).isEqualTo(10);
        assertThat(completed).hasSizeGreaterThanOrEqualTo(5);
    }
}
