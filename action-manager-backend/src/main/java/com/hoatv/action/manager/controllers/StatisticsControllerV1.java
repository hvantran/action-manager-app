package com.hoatv.action.manager.controllers;

import com.hoatv.action.manager.dtos.StatisticsSummaryDTO;
import com.hoatv.action.manager.services.ActionManagerStatistics;
import com.hoatv.action.manager.services.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping(value = "/v1/statistics", produces = MediaType.APPLICATION_JSON_VALUE)
public class StatisticsControllerV1 {

    private final ActionManagerStatistics actionManagerStatistics;
    private final StatisticsService statisticsService;

    @Autowired
    public StatisticsControllerV1(
            ActionManagerStatistics actionManagerStatistics,
            StatisticsService statisticsService) {
        this.actionManagerStatistics = actionManagerStatistics;
        this.statisticsService = statisticsService;
    }

    @GetMapping(value = "/failures", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ACTION_VIEWER', 'ACTION_MANAGER', 'ADMIN')")
    public ResponseEntity<FailureStatisticsDTO> getFailureStatistics() {
        long totalFailedJobs = actionManagerStatistics.getTotalFailedJobs();

        FailureStatisticsDTO responseBody = new FailureStatisticsDTO(totalFailedJobs, Instant.now());
        return ResponseEntity.ok(responseBody);
    }

    @GetMapping(value = "/summary", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ACTION_VIEWER', 'ACTION_MANAGER', 'ADMIN')")
    public ResponseEntity<StatisticsSummaryDTO> getStatisticsSummary(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        return ResponseEntity.ok(statisticsService.getStatisticsSummary(limit));
    }

    public static class FailureStatisticsDTO {

        private long totalFailedJobs;
        private Instant timestamp;

        public FailureStatisticsDTO(long totalFailedJobs, Instant timestamp) {
            this.totalFailedJobs = totalFailedJobs;
            this.timestamp = timestamp;
        }

        public long getTotalFailedJobs() {
            return totalFailedJobs;
        }

        public Instant getTimestamp() {
            return timestamp;
        }
    }
}
