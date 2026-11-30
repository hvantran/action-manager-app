package com.hoatv.action.manager.services;

import com.hoatv.action.manager.collections.ActionDocument;
import com.hoatv.action.manager.collections.JobDocument;
import com.hoatv.action.manager.collections.JobExecutionStatus;
import com.hoatv.action.manager.collections.JobResultDocument;
import com.hoatv.action.manager.dtos.StatisticsSummaryDTO;
import com.hoatv.action.manager.repositories.ActionDocumentRepository;
import com.hoatv.action.manager.repositories.JobDocumentRepository;
import com.hoatv.action.manager.repositories.JobExecutionResultDocumentRepository;
import com.hoatv.action.manager.services.ActionManagerStatistics.ActionStatistics;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsServiceTest {

    private ActionManagerStatistics actionManagerStatistics;

    @Mock
    private JobManagerStatistics jobManagerStatistics;

    @Mock
    private JobExecutionResultDocumentRepository jobExecutionResultDocumentRepository;

    @Mock
    private JobDocumentRepository jobDocumentRepository;

    @Mock
    private ActionDocumentRepository actionDocumentRepository;

    @Mock
    private MongoTemplate mongoTemplate;

    private StatisticsService statisticsService;

    @BeforeEach
    void setUp() {
        actionManagerStatistics = new ActionManagerStatistics();
        statisticsService = new StatisticsService(
                actionManagerStatistics,
                jobManagerStatistics,
                jobExecutionResultDocumentRepository,
                jobDocumentRepository,
                actionDocumentRepository,
                mongoTemplate
        );
    }

    @Test
    void testGetStatisticsSummaryAggregatesCountsDurationAndFailures() {
        actionManagerStatistics.initActionStatistics("action-1", ActionStatistics.builder()
                .numberOfJobs(new AtomicLong(5))
                .numberOfSuccessJobs(new AtomicLong(3))
                .numberOfFailureJobs(new AtomicLong(2))
                .numberOfPendingJobs(new AtomicLong(0))
                .numberOfScheduleJobs(new AtomicLong(1))
                .build());
        actionManagerStatistics.initActionStatistics("action-2", ActionStatistics.builder()
                .numberOfJobs(new AtomicLong(3))
                .numberOfSuccessJobs(new AtomicLong(2))
                .numberOfFailureJobs(new AtomicLong(0))
                .numberOfPendingJobs(new AtomicLong(1))
                .numberOfScheduleJobs(new AtomicLong(0))
                .build());

        when(jobManagerStatistics.getTotalNumberOfActiveJobs()).thenReturn(1L);

        Document aggDoc = new Document("avgElapsedTime", 1500.0);
        AggregationResults<Document> aggResults = new AggregationResults<>(List.of(aggDoc), new Document());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq(JobResultDocument.class), eq(Document.class)))
                .thenReturn(aggResults);

        JobResultDocument failingResult = JobResultDocument.builder()
                .jobId("job-1")
                .actionId("action-1")
                .jobExecutionStatus(JobExecutionStatus.FAILURE)
                .failureNotes("Connection timeout")
                .elapsedTime(2500L)
                .updatedAt(1700000000000L)
                .build();
        when(jobExecutionResultDocumentRepository.findByJobExecutionStatusOrderByUpdatedAtDesc(
                eq(JobExecutionStatus.FAILURE), eq(PageRequest.of(0, 10))))
                .thenReturn(List.of(failingResult));

        ActionDocument actionDoc = ActionDocument.builder()
                .hash("action-1")
                .actionName("Price Poller")
                .build();
        when(actionDocumentRepository.findByHashIn(Set.of("action-1")))
                .thenReturn(List.of(actionDoc));

        JobDocument jobDoc = JobDocument.builder()
                .hash("job-1")
                .actionId("action-1")
                .jobName("Fetch Lazada")
                .build();
        when(jobDocumentRepository.findAllById(List.of("job-1")))
                .thenReturn(List.of(jobDoc));

        StatisticsSummaryDTO summary = statisticsService.getStatisticsSummary(10);

        assertEquals(2L, summary.getTotalActions());
        assertEquals(8L, summary.getTotalJobs());
        assertEquals(5L, summary.getSuccessJobs());
        assertEquals(2L, summary.getFailedJobs());
        assertEquals(1L, summary.getPendingJobs());
        assertEquals(1L, summary.getProcessingJobs());
        assertEquals(1500.0, summary.getAverageElapsedTimeMs());
        assertEquals("00:00:01.500", summary.getAverageElapsedTime());
        assertNotNull(summary.getTimestamp());

        assertEquals(1, summary.getRecentFailingJobs().size());
        assertEquals("Fetch Lazada", summary.getRecentFailingJobs().get(0).getJobName());
        assertEquals("Price Poller", summary.getRecentFailingJobs().get(0).getActionName());
        assertEquals("Connection timeout", summary.getRecentFailingJobs().get(0).getFailureNotes());

        assertEquals(1, summary.getTopFailingActions().size());
        assertEquals("action-1", summary.getTopFailingActions().get(0).getActionId());
        assertEquals("Price Poller", summary.getTopFailingActions().get(0).getActionName());
        assertEquals(2L, summary.getTopFailingActions().get(0).getFailedJobsCount());
        assertEquals(5L, summary.getTopFailingActions().get(0).getTotalJobsCount());
    }

    @Test
    void testGetStatisticsSummaryWhenEmpty() {
        when(jobManagerStatistics.getTotalNumberOfActiveJobs()).thenReturn(0L);
        AggregationResults<Document> emptyResults = new AggregationResults<>(List.of(), new Document());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq(JobResultDocument.class), eq(Document.class)))
                .thenReturn(emptyResults);
        when(jobExecutionResultDocumentRepository.findByJobExecutionStatusOrderByUpdatedAtDesc(
                eq(JobExecutionStatus.FAILURE), eq(PageRequest.of(0, 10))))
                .thenReturn(List.of());

        StatisticsSummaryDTO summary = statisticsService.getStatisticsSummary(0);

        assertEquals(0L, summary.getTotalJobs());
        assertEquals(0.0, summary.getAverageElapsedTimeMs());
        assertEquals("00:00:00.0", summary.getAverageElapsedTime());
        assertEquals(0, summary.getRecentFailingJobs().size());
        assertEquals(0, summary.getTopFailingActions().size());
    }
}
