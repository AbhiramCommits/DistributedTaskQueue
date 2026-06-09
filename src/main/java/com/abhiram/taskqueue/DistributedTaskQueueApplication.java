package com.abhiram.taskqueue;

import com.abhiram.taskqueue.model.Job;
import com.abhiram.taskqueue.repository.JobRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;
import java.util.UUID;

@SpringBootApplication
public class DistributedTaskQueueApplication {

    public static void main(String[] args) {
        SpringApplication.run(DistributedTaskQueueApplication.class, args);
    }

    @Bean
    ApplicationRunner seedJobs(JobRepository jobRepository) {
        return args -> {
            if (jobRepository.count() > 0) {
                return;
            }

            List<Job> jobs = List.of(
                    Job.builder()
                            .id(UUID.fromString("11111111-1111-1111-1111-111111111101"))
                            .jobType("EMAIL_NOTIFICATION")
                            .payload("{\"to\":\"user1@example.com\",\"subject\":\"Welcome\"}")
                            .status(Job.Status.PENDING)
                            .consumerGroup(0)
                            .priority(1)
                            .build(),
                    Job.builder()
                            .id(UUID.fromString("11111111-1111-1111-1111-111111111102"))
                            .jobType("REPORT_GENERATION")
                            .payload("{\"reportType\":\"monthly\",\"userId\":42}")
                            .status(Job.Status.PENDING)
                            .consumerGroup(1)
                            .priority(2)
                            .build(),
                    Job.builder()
                            .id(UUID.fromString("11111111-1111-1111-1111-111111111103"))
                            .jobType("IMAGE_PROCESSING")
                            .payload("{\"imageUrl\":\"https://cdn.example.com/img/photo.png\",\"operations\":[\"resize\",\"watermark\"]}")
                            .status(Job.Status.PENDING)
                            .consumerGroup(2)
                            .priority(2)
                            .build(),
                    Job.builder()
                            .id(UUID.fromString("11111111-1111-1111-1111-111111111104"))
                            .jobType("DATA_BACKUP")
                            .payload("{\"source\":\"/data/production\",\"destination\":\"s3://backups/daily/\"}")
                            .status(Job.Status.IN_PROGRESS)
                            .consumerGroup(3)
                            .priority(3)
                            .startedAt(java.time.Instant.now().minusSeconds(120))
                            .build(),
                    Job.builder()
                            .id(UUID.fromString("11111111-1111-1111-1111-111111111105"))
                            .jobType("EMAIL_NOTIFICATION")
                            .payload("{\"to\":\"admin@example.com\",\"subject\":\"System Alert: Disk 85% full\"}")
                            .status(Job.Status.COMPLETED)
                            .consumerGroup(0)
                            .priority(1)
                            .startedAt(java.time.Instant.now().minusSeconds(300))
                            .completedAt(java.time.Instant.now().minusSeconds(280))
                            .build(),
                    Job.builder()
                            .id(UUID.fromString("11111111-1111-1111-1111-111111111106"))
                            .jobType("REPORT_GENERATION")
                            .payload("{\"reportType\":\"weekly\",\"userId\":99}")
                            .status(Job.Status.FAILED)
                            .consumerGroup(1)
                            .priority(3)
                            .retryCount(3)
                            .startedAt(java.time.Instant.now().minusSeconds(180))
                            .completedAt(java.time.Instant.now().minusSeconds(160))
                            .build(),
                    Job.builder()
                            .id(UUID.fromString("11111111-1111-1111-1111-111111111107"))
                            .jobType("VIDEO_TRANSCODING")
                            .payload("{\"videoUrl\":\"s3://media/raw/interview.mp4\",\"format\":\"h265\"}")
                            .status(Job.Status.PENDING)
                            .consumerGroup(2)
                            .priority(1)
                            .build(),
                    Job.builder()
                            .id(UUID.fromString("11111111-1111-1111-1111-111111111108"))
                            .jobType("ML_INFERENCE")
                            .payload("{\"model\":\"sentiment-v3\",\"text\":\"I love this product!\"}")
                            .status(Job.Status.PENDING)
                            .consumerGroup(3)
                            .priority(2)
                            .build(),
                    Job.builder()
                            .id(UUID.fromString("11111111-1111-1111-1111-111111111109"))
                            .jobType("DATA_EXPORT")
                            .payload("{\"format\":\"csv\",\"query\":\"SELECT * FROM orders WHERE created_at > NOW() - INTERVAL '7 days'\"}")
                            .status(Job.Status.DEAD_LETTER)
                            .consumerGroup(0)
                            .priority(2)
                            .retryCount(3)
                            .build(),
                    Job.builder()
                            .id(UUID.fromString("11111111-1111-1111-1111-111111111110"))
                            .jobType("PASSWORD_RESET")
                            .payload("{\"userId\":256,\"token\":\"abc123xyz\"}")
                            .status(Job.Status.PENDING)
                            .consumerGroup(1)
                            .priority(3)
                            .build()
            );

            jobRepository.saveAll(jobs);
        };
    }
}
