package com.hoatv.action.manager.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.hoatv.action.manager.collections.ActionDocument;
import com.hoatv.action.manager.collections.JobDocument;
import com.hoatv.action.manager.collections.JobExecutionHistoryDocument;
import com.hoatv.action.manager.collections.JobExecutionStatus;
import com.hoatv.action.manager.collections.JobResultDocument;
import com.hoatv.action.manager.collections.JobState;
import com.hoatv.action.manager.collections.JobStatus;
import com.hoatv.action.manager.dtos.JobCategory;
import com.hoatv.action.manager.dtos.JobExecutionHistoryDTO;
import com.hoatv.action.manager.dtos.JobOverviewDTO;
import com.hoatv.action.manager.repositories.JobDocumentRepository;
import com.hoatv.action.manager.repositories.JobExecutionHistoryRepository;
import com.hoatv.action.manager.repositories.JobExecutionResultDocumentRepository;
import com.hoatv.fwk.common.exceptions.EntityNotFoundException;
import org.mockito.ArgumentCaptor;

@ExtendWith(MockitoExtension.class)
class JobManagerServiceImplTest {

    @Mock
    private JobDocumentRepository jobDocumentRepository;

    @Mock
    private JobExecutionResultDocumentRepository jobExecutionResultDocumentRepository;

    @Mock
    private JobExecutionHistoryRepository jobExecutionHistoryRepository;

    @Mock
    private ScriptEngineService scriptEngineService;

    @Mock
    private JobManagerStatistics jobManagerStatistics;

    @Mock
    private KafkaConsumerStatusService kafkaConsumerStatusService;

    @Mock
    private org.springframework.data.mongodb.core.MongoTemplate mongoTemplate;

    @Mock
    private OutboundJobAuthBinder outboundJobAuthBinder;

    private JobManagerServiceImpl jobManagerService;

    @BeforeEach
    void setUp() {
        jobManagerService = new JobManagerServiceImpl(
            scriptEngineService,
            jobDocumentRepository,
            jobManagerStatistics,
            jobExecutionResultDocumentRepository,
            jobExecutionHistoryRepository,
            mongoTemplate,
            kafkaConsumerStatusService,
            outboundJobAuthBinder
        );
    }

    @Test
    void testGetJobsFromActionWithoutSearch() {
        String actionId = "action123";
        PageRequest pageRequest = PageRequest.of(0, 10);
        List<JobDocument> jobDocuments = Collections.emptyList();
        Page<JobDocument> jobPage = new PageImpl<>(jobDocuments, pageRequest, 0);

        when(jobDocumentRepository.findJobByActionId(eq(actionId), eq(pageRequest)))
            .thenReturn(jobPage);
        when(jobExecutionResultDocumentRepository.findByJobIdIn(any()))
            .thenReturn(Collections.emptyList());

        Page<JobOverviewDTO> result = jobManagerService.getJobsFromAction(actionId, pageRequest, null);

        assertNotNull(result);
        assertEquals(0, result.getTotalElements());
        verify(jobDocumentRepository).findJobByActionId(eq(actionId), eq(pageRequest));
        verify(jobDocumentRepository, never()).findJobByActionIdAndJobNameContainingIgnoreCase(anyString(), anyString(), any());
    }

    @Test
    void testGetJobsFromActionWithEmptySearch() {
        String actionId = "action123";
        PageRequest pageRequest = PageRequest.of(0, 10);
        List<JobDocument> jobDocuments = Collections.emptyList();
        Page<JobDocument> jobPage = new PageImpl<>(jobDocuments, pageRequest, 0);

        when(jobDocumentRepository.findJobByActionId(eq(actionId), eq(pageRequest)))
            .thenReturn(jobPage);
        when(jobExecutionResultDocumentRepository.findByJobIdIn(any()))
            .thenReturn(Collections.emptyList());

        Page<JobOverviewDTO> result = jobManagerService.getJobsFromAction(actionId, pageRequest, "   ");

        assertNotNull(result);
        assertEquals(0, result.getTotalElements());
        verify(jobDocumentRepository).findJobByActionId(eq(actionId), eq(pageRequest));
        verify(jobDocumentRepository, never()).findJobByActionIdAndJobNameContainingIgnoreCase(anyString(), anyString(), any());
    }

    @Test
    void testGetJobsFromActionWithSearch() {
        String actionId = "action123";
        String searchText = "test";
        PageRequest pageRequest = PageRequest.of(0, 10);
        List<JobDocument> jobDocuments = Collections.emptyList();
        Page<JobDocument> jobPage = new PageImpl<>(jobDocuments, pageRequest, 0);

        when(jobDocumentRepository.findJobByActionIdAndJobNameContainingIgnoreCase(
            eq(actionId), eq(searchText), eq(pageRequest)))
            .thenReturn(jobPage);
        when(jobExecutionResultDocumentRepository.findByJobIdIn(any()))
            .thenReturn(Collections.emptyList());

        Page<JobOverviewDTO> result = jobManagerService.getJobsFromAction(actionId, pageRequest, searchText);

        assertNotNull(result);
        assertEquals(0, result.getTotalElements());
        verify(jobDocumentRepository).findJobByActionIdAndJobNameContainingIgnoreCase(
            eq(actionId), eq(searchText), eq(pageRequest));
        verify(jobDocumentRepository, never()).findJobByActionId(anyString(), any());
    }

    @Test
    void testGetJobsFromActionWithSearchTrimsWhitespace() {
        String actionId = "action123";
        String searchText = "  test  ";
        String trimmedSearchText = "test";
        PageRequest pageRequest = PageRequest.of(0, 10);
        List<JobDocument> jobDocuments = Collections.emptyList();
        Page<JobDocument> jobPage = new PageImpl<>(jobDocuments, pageRequest, 0);

        when(jobDocumentRepository.findJobByActionIdAndJobNameContainingIgnoreCase(
            eq(actionId), eq(trimmedSearchText), eq(pageRequest)))
            .thenReturn(jobPage);
        when(jobExecutionResultDocumentRepository.findByJobIdIn(any()))
            .thenReturn(Collections.emptyList());

        Page<JobOverviewDTO> result = jobManagerService.getJobsFromAction(actionId, pageRequest, searchText);

        assertNotNull(result);
        verify(jobDocumentRepository).findJobByActionIdAndJobNameContainingIgnoreCase(
            eq(actionId), eq(trimmedSearchText), eq(pageRequest));
    }

    @Test
    void testGetJobsFromActionWhenJobHasNoExecutionResult() {
        String actionId = "action123";
        PageRequest pageRequest = PageRequest.of(0, 10);
        JobDocument jobDocument = JobDocument.builder()
                .hash("job123")
                .jobName("test-job")
                .jobStatus(com.hoatv.action.manager.collections.JobStatus.ACTIVE)
                .actionId(actionId)
                .isScheduled(false)
                .build();
        Page<JobDocument> jobPage = new PageImpl<>(List.of(jobDocument), pageRequest, 1);

        when(jobDocumentRepository.findJobByActionId(eq(actionId), eq(pageRequest)))
                .thenReturn(jobPage);
        when(jobExecutionResultDocumentRepository.findByJobIdIn(any()))
                .thenReturn(Collections.emptyList());
        when(kafkaConsumerStatusService.hasActiveConsumer(eq("test-job")))
                .thenReturn(false);

        Page<JobOverviewDTO> result = jobManagerService.getJobsFromAction(actionId, pageRequest, null);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        JobOverviewDTO jobOverviewDTO = result.getContent().get(0);
        assertNotNull(jobOverviewDTO);
        assertEquals("test-job", jobOverviewDTO.getName());
        assertEquals("ACTIVE", jobOverviewDTO.getStatus());
        assertEquals("", jobOverviewDTO.getJobExecutionStatus());
        assertEquals("", jobOverviewDTO.getJobState());
    }

    @Test
    void testGetJobExecutionsReturnsPaginatedHistory() {
        String jobId = "job-1";
        PageRequest pageRequest = PageRequest.of(0, 10);
        JobDocument jobDocument = JobDocument.builder().hash(jobId).jobName("test-job").build();
        JobExecutionHistoryDocument historyDoc = JobExecutionHistoryDocument.builder()
                .hash("exec-1")
                .jobId(jobId)
                .actionId("action-1")
                .jobState(JobState.COMPLETED)
                .jobExecutionStatus(JobExecutionStatus.SUCCESS)
                .output("{\"count\": 42}")
                .startedAt(1000L)
                .endedAt(2500L)
                .elapsedTime(1500L)
                .createdAt(1000L)
                .updatedAt(2500L)
                .build();

        when(jobDocumentRepository.findById(jobId)).thenReturn(Optional.of(jobDocument));
        when(jobExecutionHistoryRepository.findByJobId(jobId, pageRequest))
                .thenReturn(new PageImpl<>(List.of(historyDoc), pageRequest, 1));

        Page<JobExecutionHistoryDTO> result = jobManagerService.getJobExecutions(jobId, pageRequest);

        assertEquals(1, result.getTotalElements());
        JobExecutionHistoryDTO dto = result.getContent().get(0);
        assertEquals("exec-1", dto.getHash());
        assertEquals(jobId, dto.getJobId());
        assertEquals("SUCCESS", dto.getExecutionStatus());
        assertEquals("COMPLETED", dto.getState());
        assertEquals("{\"count\": 42}", dto.getOutput());
        assertEquals(1500L, dto.getElapsedTimeMs());
    }

    @Test
    void testGetJobExecutionsThrowsWhenJobNotFound() {
        String jobId = "missing-job";
        PageRequest pageRequest = PageRequest.of(0, 10);
        when(jobDocumentRepository.findById(jobId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> jobManagerService.getJobExecutions(jobId, pageRequest));
    }

    @Test
    void testProcessJobPersistsExecutionHistoryRecord() {
        String jobId = "job-1";
        String actionId = "action-1";
        JobDocument jobDocument = JobDocument.builder()
                .hash(jobId)
                .actionId(actionId)
                .jobName("sync-job")
                .jobCategory(JobCategory.IO)
                .jobStatus(JobStatus.ACTIVE)
                .jobContent("var x = 1;")
                .configurations("{}")
                .outputTargets(List.of("CONSOLE"))
                .isAsync(false)
                .isScheduled(false)
                .build();
        ActionDocument actionDocument = ActionDocument.builder()
                .hash(actionId)
                .actionName("test-action")
                .configurations("{}")
                .build();
        JobResultDocument jobResultDocument = JobResultDocument.builder()
                .hash("res-1")
                .jobId(jobId)
                .actionId(actionId)
                .jobExecutionStatus(JobExecutionStatus.PENDING)
                .build();

        when(outboundJobAuthBinder.run(any())).thenReturn(new JobResult("execution-output"));

        jobManagerService.processJob(jobDocument, jobResultDocument, actionDocument, (prev, next) -> {}, false);

        ArgumentCaptor<JobExecutionHistoryDocument> historyCaptor =
                ArgumentCaptor.forClass(JobExecutionHistoryDocument.class);
        verify(jobExecutionHistoryRepository, atLeast(2)).save(historyCaptor.capture());

        List<JobExecutionHistoryDocument> savedDocs = historyCaptor.getAllValues();
        JobExecutionHistoryDocument finalDoc = savedDocs.get(savedDocs.size() - 1);
        assertEquals(jobId, finalDoc.getJobId());
        assertEquals(actionId, finalDoc.getActionId());
        assertEquals(JobState.COMPLETED, finalDoc.getJobState());
        assertEquals(JobExecutionStatus.SUCCESS, finalDoc.getJobExecutionStatus());
        assertEquals("execution-output", finalDoc.getOutput());
    }

    @Test
    void testDeleteJobAlsoDeletesExecutionHistory() {
        String jobId = "job-1";
        JobDocument jobDocument = JobDocument.builder()
                .hash(jobId)
                .jobName("test-job")
                .isScheduled(false)
                .jobStatus(JobStatus.ACTIVE)
                .build();
        JobResultDocument jobResultDocument = JobResultDocument.builder().hash("res-1").jobId(jobId).build();

        when(jobDocumentRepository.findById(jobId)).thenReturn(Optional.of(jobDocument));
        when(jobExecutionResultDocumentRepository.findByJobId(jobId)).thenReturn(jobResultDocument);

        jobManagerService.delete(jobId);

        verify(jobDocumentRepository).delete(jobDocument);
        verify(jobExecutionResultDocumentRepository).delete(jobResultDocument);
        verify(jobExecutionHistoryRepository).deleteByJobId(jobId);
    }

    @Test
    void testProcessNonePersistenceJobReturnsSuccessResult() {
        JobDocument jobDocument = JobDocument.builder()
                .jobName("dry-run-job")
                .jobCategory(JobCategory.IO)
                .configurations("{}")
                .jobContent("return 'ok';")
                .build();
        ActionDocument actionDocument = ActionDocument.builder()
                .actionName("test-action")
                .configurations("{}")
                .build();
        when(outboundJobAuthBinder.run(any())).thenReturn(new JobResult(java.util.Map.of("count", 3)));

        com.hoatv.action.manager.dtos.DryRunResultDTO result =
                jobManagerService.processNonePersistenceJob(jobDocument, actionDocument);

        assertEquals("dry-run-job", result.getJobName());
        assertEquals(JobExecutionStatus.SUCCESS, result.getStatus());
        assertEquals(java.util.Map.of("count", 3), result.getResult());
    }

    @Test
    void testProcessNonePersistenceJobReturnsFailureWhenJobResultHasException() {
        JobDocument jobDocument = JobDocument.builder()
                .jobName("dry-run-job")
                .jobCategory(JobCategory.IO)
                .configurations("{}")
                .jobContent("return 'bad';")
                .build();
        ActionDocument actionDocument = ActionDocument.builder()
                .actionName("test-action")
                .configurations("{}")
                .build();
        when(outboundJobAuthBinder.run(any())).thenReturn(new JobResult(null, "Script returned error"));

        com.hoatv.action.manager.dtos.DryRunResultDTO result =
                jobManagerService.processNonePersistenceJob(jobDocument, actionDocument);

        assertEquals(JobExecutionStatus.FAILURE, result.getStatus());
        assertEquals("Script returned error", result.getErrorMessage());
    }

    @Test
    void testProcessNonePersistenceJobCapturesExceptionAndStackTrace() {
        JobDocument jobDocument = JobDocument.builder()
                .jobName("dry-run-job")
                .jobCategory(JobCategory.IO)
                .configurations("{}")
                .jobContent("throw new Error('boom');")
                .build();
        ActionDocument actionDocument = ActionDocument.builder()
                .actionName("test-action")
                .configurations("{}")
                .build();
        when(outboundJobAuthBinder.run(any())).thenThrow(new RuntimeException("Script failed"));

        com.hoatv.action.manager.dtos.DryRunResultDTO result =
                jobManagerService.processNonePersistenceJob(jobDocument, actionDocument);

        assertEquals(JobExecutionStatus.FAILURE, result.getStatus());
        assertEquals("Script failed", result.getErrorMessage());
        assertNotNull(result.getStackTrace());
    }
}
