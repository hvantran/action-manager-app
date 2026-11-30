package com.hoatv.action.manager.controllers;

import com.hoatv.action.manager.dtos.StatisticsSummaryDTO;
import com.hoatv.action.manager.dtos.StatisticsSummaryDTO.FailingActionDTO;
import com.hoatv.action.manager.dtos.StatisticsSummaryDTO.FailingJobDTO;
import com.hoatv.action.manager.services.ActionManagerStatistics;
import com.hoatv.action.manager.services.StatisticsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StatisticsControllerV1.class)
@ContextConfiguration(classes = {StatisticsControllerV1.class, TestConfig.TestSecurityConfig.class})
class StatisticsControllerV1Test {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MongoDatabaseFactory mongoDatabaseFactory;

    @MockBean
    private ActionManagerStatistics actionManagerStatistics;

    @MockBean
    private StatisticsService statisticsService;

    @WithMockUser(roles = "ACTION_VIEWER")
    @Test
    void testGetFailureStatistics() throws Exception {
        when(actionManagerStatistics.getTotalFailedJobs()).thenReturn(3L);

        mockMvc.perform(get("/v1/statistics/failures"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFailedJobs").value(3))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @WithMockUser(roles = "ACTION_VIEWER")
    @Test
    void testGetStatisticsSummary() throws Exception {
        StatisticsSummaryDTO dto = StatisticsSummaryDTO.builder()
                .totalActions(4L)
                .totalJobs(12L)
                .successJobs(8L)
                .failedJobs(2L)
                .pendingJobs(1L)
                .processingJobs(1L)
                .averageElapsedTimeMs(1250.5)
                .averageElapsedTime("00:00:01.251")
                .recentFailingJobs(List.of(FailingJobDTO.builder()
                        .jobId("job-1")
                        .jobName("Job One")
                        .actionId("action-1")
                        .actionName("Action One")
                        .failureNotes("Timeout")
                        .elapsedTimeMs(2000L)
                        .updatedAt(1700000000000L)
                        .build()))
                .topFailingActions(List.of(FailingActionDTO.builder()
                        .actionId("action-1")
                        .actionName("Action One")
                        .failedJobsCount(2L)
                        .totalJobsCount(5L)
                        .build()))
                .timestamp(Instant.now())
                .build();

        when(statisticsService.getStatisticsSummary(10)).thenReturn(dto);

        mockMvc.perform(get("/v1/statistics/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActions").value(4))
                .andExpect(jsonPath("$.totalJobs").value(12))
                .andExpect(jsonPath("$.successJobs").value(8))
                .andExpect(jsonPath("$.failedJobs").value(2))
                .andExpect(jsonPath("$.pendingJobs").value(1))
                .andExpect(jsonPath("$.processingJobs").value(1))
                .andExpect(jsonPath("$.averageElapsedTimeMs").value(1250.5))
                .andExpect(jsonPath("$.averageElapsedTime").value("00:00:01.251"))
                .andExpect(jsonPath("$.recentFailingJobs[0].jobId").value("job-1"))
                .andExpect(jsonPath("$.recentFailingJobs[0].jobName").value("Job One"))
                .andExpect(jsonPath("$.topFailingActions[0].actionId").value("action-1"))
                .andExpect(jsonPath("$.topFailingActions[0].failedJobsCount").value(2));
    }
}
