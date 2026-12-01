package com.hoatv.action.manager.api;

import com.hoatv.action.manager.collections.JobDocument;
import com.hoatv.action.manager.collections.JobExecutionStatus;
import com.hoatv.action.manager.collections.JobResultDocument;
import com.hoatv.action.manager.dtos.DryRunResultDTO;
import com.hoatv.action.manager.dtos.JobDefinitionDTO;
import com.hoatv.action.manager.dtos.JobDetailDTO;
import com.hoatv.action.manager.dtos.JobExecutionHistoryDTO;
import com.hoatv.action.manager.dtos.JobOverviewDTO;
import com.hoatv.action.manager.repositories.JobDocumentRepository;
import com.hoatv.action.manager.services.ActionExecutionContext;
import com.hoatv.fwk.common.ultilities.Pair;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

public interface JobManagerService {

    void pause(String jobHash);

    void delete(String jobId);

    void update(String hash, JobDefinitionDTO jobDefinitionDTO);

    JobDocument getJobDocument(String hash);

    JobDetailDTO getJobDetails(String hash);

    Page<JobExecutionHistoryDTO> getJobExecutions(String jobId, PageRequest pageRequest);
    List<JobDocumentRepository.JobIdImmutable> getJobIdsByAction(String actionId);

    Page<JobOverviewDTO> getOverviewJobs(PageRequest pageRequest);

    Page<JobOverviewDTO> getOverviewJobs(PageRequest pageRequest, JobExecutionStatus statusFilter);

    void deleteJobsByActionId(String actionId);

    void processJob(ImmutableJob immutableJob, 
                    JobResultDocument jobResultDocument,
                    ImmutableAction immutableAction,
                    BiConsumer<JobExecutionStatus, JobExecutionStatus> callback, 
                    boolean isRelayAction);

    void processBulkJobs(ActionExecutionContext actionExecutionContext);

    void processBulkJobs(List<ActionExecutionContext> actionExecutionContexts);

    Page<JobOverviewDTO> getJobsFromAction(String actionId, 
                                           PageRequest pageRequest,
                                           String searchText);

    DryRunResultDTO processNonePersistenceJob(ImmutableJob immutableJob, ImmutableAction immutableAction);

    Pair<String, String> initialJobs(JobDefinitionDTO jobDefinitionDTO, 
                                     String actionId);

    Map<String, String> getJobsFromAction(String actionId, 
                                          Predicate<JobResultDocument> filter);

    Map<String, String> getEnabledScheduledJobs(String actionId);

    /***
     * Get enable one time execution job
     * @param actionId
     * @return a map of job id and job result id
     */
    Map<String, String> getEnabledOnetimeJobs(String actionId);

    Map<String, Map<String, String>> getEnabledScheduleJobsGroupByActionId(Set<String> actionIds);
}
