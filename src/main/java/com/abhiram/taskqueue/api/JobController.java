package com.abhiram.taskqueue.api;

import com.abhiram.taskqueue.model.Job;
import com.abhiram.taskqueue.producer.TaskProducer;
import com.abhiram.taskqueue.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final TaskProducer taskProducer;
    private final JobRepository jobRepository;

    @PostMapping
    public ResponseEntity<Job> submitJob(@RequestBody SubmitJobRequest request) {
        String userId = request.userId() != null ? request.userId() : "default";
        Job job = taskProducer.submitJob(request.jobType(), request.payload(), request.priority(), userId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(job);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Job> getJob(@PathVariable UUID id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
        return ResponseEntity.ok(job);
    }

    @GetMapping
    public ResponseEntity<List<Job>> listJobs(@RequestParam(required = false) Job.Status status) {
        List<Job> jobs = status != null
                ? jobRepository.findByStatus(status)
                : jobRepository.findAll();
        return ResponseEntity.ok(jobs);
    }

    @GetMapping("/stats")
    public ResponseEntity<JobStats> getStats() {
        List<Object[]> statusCounts = jobRepository.countJobsByStatus();
        List<Job> allJobs = jobRepository.findAll();

        JobStats stats = new JobStats();

        for (Object[] row : statusCounts) {
            Job.Status status = (Job.Status) row[0];
            long count = (Long) row[1];
            switch (status) {
                case PENDING -> stats.setPending(count);
                case IN_PROGRESS -> stats.setInProgress(count);
                case COMPLETED -> stats.setCompleted(count);
                case FAILED -> stats.setFailed(count);
                case DEAD_LETTER -> stats.setDeadLetter(count);
            }
        }

        long[] groupCounts = new long[4];
        for (Job job : allJobs) {
            int group = job.getConsumerGroup();
            if (group >= 0 && group < 4) {
                groupCounts[group]++;
            }
        }
        stats.setConsumerGroups(groupCounts);

        return ResponseEntity.ok(stats);
    }
}
