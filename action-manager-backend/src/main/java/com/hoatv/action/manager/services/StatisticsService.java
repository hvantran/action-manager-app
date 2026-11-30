package com.hoatv.action.manager.services;

import com.hoatv.action.manager.collections.ActionDocument;
import com.hoatv.action.manager.collections.JobDocument;
import com.hoatv.action.manager.collections.JobExecutionStatus;
import com.hoatv.action.manager.collections.JobResultDocument;
import com.hoatv.action.manager.dtos.StatisticsSummaryDTO;
import com.hoatv.action.manager.dtos.StatisticsSummaryDTO.FailingActionDTO;
import com.hoatv.action.manager.dtos.StatisticsSummaryDTO.FailingJobDTO;
import com.hoatv.action.manager.repositories.ActionDocumentRepository;
import com.hoatv.action.manager.repositories.JobDocumentRepository;
import com.hoatv.action.manager.repositories.JobExecutionResultDocumentRepository;
import com.hoatv.action.manager.services.ActionManagerStatistics.ActionStatistics;
import org.apache.commons.lang3.time.DurationFormatUtils;
import org.bson.Document;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StatisticsService {

    private static final int DEFAULT_FAILING_LIMIT = 10;
    private static final int MAX_FAILING_LIMIT = 50;

    private final ActionManagerStatistics actionManagerStatistics;
    private final JobManagerStatistics jobManagerStatistics;
    private final JobExecutionResultDocumentRepository jobExecutionResultDocumentRepository;
    private final JobDocumentRepository jobDocumentRepository;
    private final ActionDocumentRepository actionDocumentRepository;
    private final MongoTemplate mongoTemplate;

    public StatisticsService(
            ActionManagerStatistics actionManagerStatistics,
            JobManagerStatistics jobManagerStatistics,
            JobExecutionResultDocumentRepository jobExecutionResultDocumentRepository,
            JobDocumentRepository jobDocumentRepository,
            ActionDocumentRepository actionDocumentRepository,
            MongoTemplate mongoTemplate) {
        this.actionManagerStatistics = actionManagerStatistics;
        this.jobManagerStatistics = jobManagerStatistics;
        this.jobExecutionResultDocumentRepository = jobExecutionResultDocumentRepository;
        this.jobDocumentRepository = jobDocumentRepository;
        this.actionDocumentRepository = actionDocumentRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public StatisticsSummaryDTO getStatisticsSummary(int limit) {
        int effectiveLimit = Math.max(1, Math.min(limit <= 0 ? DEFAULT_FAILING_LIMIT : limit, MAX_FAILING_LIMIT));

        double avgElapsedMs = calculateAverageElapsedTimeMs();
        String formattedAvgElapsed = avgElapsedMs > 0
                ? DurationFormatUtils.formatDuration(Math.round(avgElapsedMs), "HH:mm:ss.S")
                : "00:00:00.0";

        List<JobResultDocument> recentFailures = jobExecutionResultDocumentRepository
                .findByJobExecutionStatusOrderByUpdatedAtDesc(
                        JobExecutionStatus.FAILURE, PageRequest.of(0, effectiveLimit));

        List<Map.Entry<String, ActionStatistics>> topFailingActionEntries =
                actionManagerStatistics.getTopFailingActions(effectiveLimit);

        Set<String> actionIds = new HashSet<>();
        recentFailures.stream()
                .map(JobResultDocument::getActionId)
                .filter(Objects::nonNull)
                .forEach(actionIds::add);
        topFailingActionEntries.stream()
                .map(Map.Entry::getKey)
                .filter(Objects::nonNull)
                .forEach(actionIds::add);

        Map<String, ActionDocument> actionMap = actionIds.isEmpty()
                ? Collections.emptyMap()
                : actionDocumentRepository.findByHashIn(actionIds).stream()
                        .collect(Collectors.toMap(ActionDocument::getHash, Function.identity(), (a, b) -> a));

        List<String> failingJobIds = recentFailures.stream()
                .map(JobResultDocument::getJobId)
                .filter(Objects::nonNull)
                .toList();

        Map<String, JobDocument> jobMap = failingJobIds.isEmpty()
                ? Collections.emptyMap()
                : toJobMap(jobDocumentRepository.findAllById(failingJobIds));

        List<FailingJobDTO> recentFailingJobs = recentFailures.stream()
                .map(result -> {
                    JobDocument job = jobMap.get(result.getJobId());
                    ActionDocument action = actionMap.get(result.getActionId());
                    return FailingJobDTO.builder()
                            .jobId(result.getJobId())
                            .jobName(job != null ? job.getJobName() : result.getJobId())
                            .actionId(result.getActionId())
                            .actionName(action != null ? action.getActionName() : result.getActionId())
                            .failureNotes(result.getFailureNotes())
                            .elapsedTimeMs(result.getElapsedTime())
                            .updatedAt(result.getUpdatedAt())
                            .build();
                })
                .toList();

        List<FailingActionDTO> topFailingActions = topFailingActionEntries.stream()
                .map(entry -> {
                    String actionId = entry.getKey();
                    ActionStatistics stats = entry.getValue();
                    ActionDocument action = actionMap.get(actionId);
                    return FailingActionDTO.builder()
                            .actionId(actionId)
                            .actionName(action != null ? action.getActionName() : actionId)
                            .failedJobsCount(stats.getNumberOfFailureJobs().get())
                            .totalJobsCount(stats.getNumberOfJobs().get())
                            .build();
                })
                .toList();

        return StatisticsSummaryDTO.builder()
                .totalActions(actionManagerStatistics.getNumberOfActions())
                .totalJobs(actionManagerStatistics.getTotalJobs())
                .successJobs(actionManagerStatistics.getTotalSuccessJobs())
                .failedJobs(actionManagerStatistics.getTotalFailedJobs())
                .pendingJobs(actionManagerStatistics.getTotalPendingJobs())
                .processingJobs(jobManagerStatistics.getTotalNumberOfActiveJobs())
                .averageElapsedTimeMs(avgElapsedMs)
                .averageElapsedTime(formattedAvgElapsed)
                .recentFailingJobs(recentFailingJobs)
                .topFailingActions(topFailingActions)
                .timestamp(Instant.now())
                .build();
    }

    private double calculateAverageElapsedTimeMs() {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where(JobResultDocument.Fields.elapsedTime).gt(0)),
                Aggregation.group().avg(JobResultDocument.Fields.elapsedTime).as("avgElapsedTime")
        );
        AggregationResults<Document> results = mongoTemplate.aggregate(
                aggregation, JobResultDocument.class, Document.class);
        Document uniqueResult = results.getUniqueMappedResult();
        if (uniqueResult == null || uniqueResult.get("avgElapsedTime") == null) {
            return 0.0;
        }
        return ((Number) uniqueResult.get("avgElapsedTime")).doubleValue();
    }

    private Map<String, JobDocument> toJobMap(Iterable<JobDocument> jobs) {
        Map<String, JobDocument> map = new java.util.HashMap<>();
        for (JobDocument job : jobs) {
            map.put(job.getHash(), job);
        }
        return map;
    }
}
