package com.abhiram.taskqueue.api;

public record SubmitJobRequest(String jobType, String payload, int priority, String userId) {}
