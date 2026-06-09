package com.abhiram.taskqueue.api;

import lombok.Getter;

@Getter
public class JobStats {

    private long pending;
    private long inProgress;
    private long completed;
    private long failed;
    private long deadLetter;
    private long[] consumerGroups;

    public void setPending(long pending) { this.pending = pending; }
    public void setInProgress(long inProgress) { this.inProgress = inProgress; }
    public void setCompleted(long completed) { this.completed = completed; }
    public void setFailed(long failed) { this.failed = failed; }
    public void setDeadLetter(long deadLetter) { this.deadLetter = deadLetter; }
    public void setConsumerGroups(long[] consumerGroups) { this.consumerGroups = consumerGroups; }
}
