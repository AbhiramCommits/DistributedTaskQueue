package com.abhiram.taskqueue.api;

import com.abhiram.taskqueue.config.ApiKeyFilter;
import com.abhiram.taskqueue.model.Job;
import com.abhiram.taskqueue.producer.TaskProducer;
import com.abhiram.taskqueue.repository.JobRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(value = JobController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = ApiKeyFilter.class))
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TaskProducer taskProducer;

    @MockBean
    private JobRepository jobRepository;

    private Job sampleJob;

    @BeforeEach
    void setUp() {
        sampleJob = Job.builder()
                .id(UUID.fromString("11111111-1111-1111-1111-111111111101"))
                .jobType("EMAIL")
                .payload("{\"to\":\"a@b.com\"}")
                .status(Job.Status.PENDING)
                .consumerGroup(0)
                .priority(1)
                .build();
    }

    @Test
    void submitJob_shouldReturn202WithJob() throws Exception {
        when(taskProducer.submitJob(anyString(), anyString(), anyInt(), anyString()))
                .thenReturn(sampleJob);

        String body = """
                {"jobType":"EMAIL","payload":"{\\"to\\":\\"a@b.com\\"}","priority":1}""";

        mockMvc.perform(post("/api/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value("11111111-1111-1111-1111-111111111101"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.jobType").value("EMAIL"));
    }

    @Test
    void getJob_shouldReturn200WithJob() throws Exception {
        when(jobRepository.findById(sampleJob.getId())).thenReturn(java.util.Optional.of(sampleJob));

        mockMvc.perform(get("/api/jobs/11111111-1111-1111-1111-111111111101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("11111111-1111-1111-1111-111111111101"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void listJobs_byStatus_shouldReturnFilteredList() throws Exception {
        when(jobRepository.findByStatus(Job.Status.PENDING)).thenReturn(List.of(sampleJob));

        mockMvc.perform(get("/api/jobs").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("11111111-1111-1111-1111-111111111101"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    void getStats_shouldReturnCountSummary() throws Exception {
        when(jobRepository.countJobsByStatus()).thenReturn(List.of(
                new Object[]{Job.Status.PENDING, 5L},
                new Object[]{Job.Status.COMPLETED, 3L}
        ));
        when(jobRepository.findAll()).thenReturn(List.of(sampleJob));

        mockMvc.perform(get("/api/jobs/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending").value(5))
                .andExpect(jsonPath("$.completed").value(3));
    }
}
