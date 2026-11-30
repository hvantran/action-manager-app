package com.hoatv.action.manager.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsSummaryDTO {

    private long totalActions;
    private long totalJobs;
    private long successJobs;
    private long failedJobs;
    private long pendingJobs;
    private long processingJobs;
    private double averageElapsedTimeMs;
    private String averageElapsedTime;
    private List<FailingJobDTO> recentFailingJobs;
    private List<FailingActionDTO> topFailingActions;
    private Instant timestamp;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FailingJobDTO {
        private String jobId;
        private String jobName;
        private String actionId;
        private String actionName;
        private String failureNotes;
        private long elapsedTimeMs;
        private long updatedAt;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FailingActionDTO {
        private String actionId;
        private String actionName;
        private long failedJobsCount;
        private long totalJobsCount;
    }
}
