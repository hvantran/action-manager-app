package com.hoatv.action.manager.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hoatv.action.manager.api.ActionManagerService;
import com.hoatv.action.manager.api.ImmutableAction;
import com.hoatv.action.manager.api.JobManagerService;
import com.hoatv.action.manager.collections.*;
import com.hoatv.action.manager.document.transformers.ActionTransformer;
import com.hoatv.action.manager.document.transformers.JobTransformer;
import com.hoatv.action.manager.dtos.ActionDefinitionDTO;
import com.hoatv.action.manager.dtos.ActionOverviewDTO;
import com.hoatv.action.manager.dtos.JobDefinitionDTO;
import com.hoatv.action.manager.dtos.RestoreResponse;
import com.hoatv.fwk.common.exceptions.EntityNotFoundException;
import com.hoatv.action.manager.repositories.ActionDocumentRepository;
import com.hoatv.action.manager.repositories.JobDocumentRepository;
import com.hoatv.action.manager.repositories.JobExecutionResultDocumentRepository;
import com.hoatv.action.manager.services.ActionManagerStatistics.ActionStatistics;
import com.hoatv.fwk.common.exceptions.InvalidArgumentException;
import com.hoatv.fwk.common.services.BiCheckedConsumer;
import com.hoatv.fwk.common.services.CheckedFunction;
import com.hoatv.fwk.common.ultilities.ObjectUtils;
import com.hoatv.fwk.common.ultilities.Pair;
import com.hoatv.fwk.common.ultilities.ZipFileUtils;
import com.hoatv.monitor.mgmt.LoggingMonitor;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.ServletOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.zip.ZipInputStream;

import static com.hoatv.action.manager.utils.ActionManagerConstants.JOB_STATUS_COUNTER_PROCESSOR;
import static com.hoatv.action.manager.utils.JobManagerConstants.VALID_JOB_STATUS_TO_RUN;

@Service
public class ActionManagerServiceImpl implements ActionManagerService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ActionManagerServiceImpl.class);

    public static final String ACTION_CONTENT_FILE = "content.json";

    private static final List<ActionStatus> VALID_ACTION_STATUS_TO_RUN = List.of(ActionStatus.ACTIVE);

    public static final String ACTION_NOT_FOUND_MESSAGE = "Cannot find action ID: ";

    private final ActionDocumentRepository actionDocumentRepository;

    private final JobDocumentRepository jobDocumentRepository;

    private final JobExecutionResultDocumentRepository jobResultDocumentRepository;

    private final JobManagerService jobManagerService;

    private final ActionManagerStatistics actionManagerStatistics;

    @Autowired
    public ActionManagerServiceImpl(
            ActionDocumentRepository actionDocumentRepository,
            JobManagerService jobManagerService,
            ActionManagerStatistics actionManagerStatistics,
            JobDocumentRepository jobDocumentRepository,
            JobExecutionResultDocumentRepository jobExecutionResultDocumentRepository
    ) {
        this.actionDocumentRepository = actionDocumentRepository;
        this.jobManagerService = jobManagerService;
        this.actionManagerStatistics = actionManagerStatistics;
        this.jobDocumentRepository = jobDocumentRepository;
        this.jobResultDocumentRepository = jobExecutionResultDocumentRepository;
    }


    @PostConstruct
    public void initialize() {
        LOGGER.info("Calculating action statistics at startup time");
        List<JobDocument> jobDocuments = jobDocumentRepository.findAll();
        Map<String, List<JobDocument>> actionJobMapping = jobDocuments.stream()
                .collect(Collectors.groupingBy(JobDocument::getActionId));

        Set<String> actionIds = jobDocuments.stream().map(JobDocument::getActionId)
                .collect(Collectors.toSet());
        actionManagerStatistics.initActionStatistics(actionIds);

        List<String> allJobIds = jobDocuments.stream().map(JobDocument::getHash).toList();
        List<JobResultDocument> jobResultDocuments = jobResultDocumentRepository.findByJobIdIn(allJobIds);

        actionJobMapping.forEach((actionId, relatedJobs) -> {
            long noScheduleJobs = relatedJobs.stream().filter(JobDocument::isScheduled).count();
            List<String> currentActionJobs = relatedJobs.stream().map(JobDocument::getHash).toList();
            Predicate<JobResultDocument> filterJobInActionPredicate = p -> currentActionJobs.contains(p.getJobId());
            List<JobResultDocument> currentJobResults = jobResultDocuments.stream()
                    .filter(filterJobInActionPredicate)
                    .toList();

            Map<JobExecutionStatus, Long> jobStatusCounter = currentJobResults.stream()
                    .collect(Collectors.groupingBy(JobResultDocument::getJobExecutionStatus, Collectors.counting()));

            ActionStatistics actionStatistics = ActionStatistics.builder()
                    .numberOfJobs(new AtomicLong(relatedJobs.size()))
                    .numberOfFailureJobs(new AtomicLong(jobStatusCounter.getOrDefault(JobExecutionStatus.FAILURE, 0L)))
                    .numberOfSuccessJobs(new AtomicLong(jobStatusCounter.getOrDefault(JobExecutionStatus.SUCCESS, 0L)))
                    .numberOfPendingJobs(new AtomicLong(jobStatusCounter.getOrDefault(JobExecutionStatus.PENDING, 0L)))
                    .numberOfScheduleJobs(new AtomicLong(noScheduleJobs))
                    .build();
            actionManagerStatistics.initActionStatistics(actionId, actionStatistics);
        });
    }

    @PostConstruct
    public void initScheduleJobsOnStartup() {
        LOGGER.info("Init the scheduled jobs per actions on startup");
        List<ActionDocument> actionDocumentList = actionDocumentRepository.findByActionStatus(ActionStatus.ACTIVE);
        Set<String> actionIdList = actionDocumentList.stream().map(ActionDocument::getHash).collect(Collectors.toSet());
        LOGGER.info("Number of active actions: {}", actionIdList.size());

        Map<String, Map<String, String>> actionJobMapping = jobManagerService.getEnabledScheduleJobsGroupByActionId(actionIdList);
        Set<String> activeScheduleActionIds = actionJobMapping.keySet();
        List<ActionDocument> activeScheduleActions = actionDocumentList.stream()
                .filter(p -> activeScheduleActionIds.contains(p.getHash()))
                .toList();
        LOGGER.info("Initial schedule jobs for actions {}", activeScheduleActionIds);

        CheckedFunction<ActionDocument, ActionExecutionContext> executionContextFunction =
                getActionExecutionContext(actionJobMapping);

        List<ActionExecutionContext> executionContexts = activeScheduleActions.stream()
                .map(executionContextFunction)
                .filter(Objects::nonNull)
                .toList();
        jobManagerService.processBulkJobs(executionContexts);
    }

    private static final Map<String, Integer> ACTION_STATUS_PRIORITY = Map.of(
            ActionStatus.ACTIVE.name(), 0,
            ActionStatus.PAUSED.name(), 1,
            ActionStatus.ARCHIVED.name(), 2,
            ActionStatus.INITIAL.name(), 3,
            ActionStatus.DELETED.name(), 4
    );

    private static final Set<String> IN_MEMORY_SORT_PROPERTIES = Set.of(
            ActionDocument.Fields.actionStatus,
            "numberOfJobs",
            "numberOfSuccessJobs",
            "numberOfFailureJobs",
            "numberOfPendingJobs",
            "numberOfScheduleJobs"
    );

    private static final Map<String, Comparator<ActionOverviewDTO>> ACTION_OVERVIEW_COMPARATORS = Map.of(
            ActionDocument.Fields.actionName,
            Comparator.comparing(ActionOverviewDTO::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)),
            ActionDocument.Fields.actionStatus,
            Comparator.comparingInt(dto -> ACTION_STATUS_PRIORITY.getOrDefault(dto.getActionStatus(), Integer.MAX_VALUE)),
            ActionDocument.Fields.createdAt,
            Comparator.comparingLong(ActionOverviewDTO::getCreatedAt),
            ActionDocument.Fields.isFavorite,
            Comparator.comparing(ActionOverviewDTO::isFavorite),
            "numberOfJobs",
            Comparator.comparingLong(ActionOverviewDTO::getNumberOfJobs),
            "numberOfSuccessJobs",
            Comparator.comparingLong(ActionOverviewDTO::getNumberOfSuccessJobs),
            "numberOfFailureJobs",
            Comparator.comparingLong(ActionOverviewDTO::getNumberOfFailureJobs),
            "numberOfPendingJobs",
            Comparator.comparingLong(ActionOverviewDTO::getNumberOfPendingJobs),
            "numberOfScheduleJobs",
            Comparator.comparingLong(ActionOverviewDTO::getNumberOfScheduleJobs)
    );

    @Override
    @LoggingMonitor(description = "Search actions with {argument0}")
    public Page<ActionOverviewDTO> search(String search, Pageable pageable) {
        return getSortedActionOverviews(
                () -> actionDocumentRepository.searchByNameOrDescription(search),
                () -> actionDocumentRepository.searchByNameOrDescription(search, pageable),
                pageable
        );
    }

    @Override
    @LoggingMonitor(description = "Get action by statuses: {argument0}, page info: ${argument1}")
    public Page<ActionOverviewDTO> getActions(List<ActionStatus> filterStatuses, Pageable pageable) {
        LOGGER.info("Get actions from statuses: {}", filterStatuses);
        return getSortedActionOverviews(
                () -> actionDocumentRepository.findByActionStatusIn(filterStatuses),
                () -> actionDocumentRepository.findByActionStatusIn(filterStatuses, pageable),
                pageable
        );
    }

    @Override
    @LoggingMonitor(description = "Get action by id {argument0}")
    public Optional<ActionDefinitionDTO> getActionById(String hash) {
        return actionDocumentRepository.findById(hash)
                .map(ActionTransformer::toActionDefinition);
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Set favorite value: {argument1} for action {argument0}")
    public ActionDefinitionDTO setFavorite(String hash, boolean isFavorite) {
        Optional<ActionDocument> actionDocumentOptional = actionDocumentRepository.findById(hash);
        ActionDocument actionDocument = actionDocumentOptional
                .orElseThrow(() -> new EntityNotFoundException(ACTION_NOT_FOUND_MESSAGE + hash));

        actionDocument.setFavorite(isFavorite);
        ActionDocument document = actionDocumentRepository.save(actionDocument);
        return ActionTransformer.toActionDefinition(document);
    }

    @Override
    @LoggingMonitor(description = "Dry dun action: {argument0.getActionName()}")
    public void dryRun(ActionDefinitionDTO actionDefinition) {
        Consumer<JobDefinitionDTO> dryRunJob = jobDefinitionDTO -> 
                jobManagerService.processNonePersistenceJob(jobDefinitionDTO, actionDefinition);
        actionDefinition.getJobs().forEach(dryRunJob);
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Process action: {argument0.getActionName()}")
    public String create(ActionDefinitionDTO actionDefinition) {
        ActionDocument actionDocument = createActionDocument(actionDefinition);
        ActionExecutionContext actionExecutionContext = getActionExecutionContextForCreate(
                actionDefinition, actionDocument);

        if (VALID_ACTION_STATUS_TO_RUN.contains(actionDocument.getActionStatus())) {
            jobManagerService.processBulkJobs(actionExecutionContext);
        } else {
            LOGGER.warn("The jobs under action {} is not run immediately " +
                            "because action status is {}, " +
                            "valid statuses to run {}",
                    actionDocument.getActionName(),
                    actionDocument.getActionStatus(),
                    VALID_ACTION_STATUS_TO_RUN);
        }

        List<JobDefinitionDTO> relatedJobs = actionDefinition.getJobs();
        long numberOfScheduleJobs = relatedJobs.stream().filter(JobDefinitionDTO::isScheduled).count();
        String actionDocumentHash = actionDocument.getHash();
        actionManagerStatistics.initActionStatistics(Set.of(actionDocumentHash));
        actionManagerStatistics.increaseNumberOfScheduleJob(actionDocumentHash, numberOfScheduleJobs);
        actionManagerStatistics.increaseNumberOfJobs(actionDocumentHash, relatedJobs.size());
        return actionDefinition.getActionName();
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Update action: {argument1.getActionName()}")
    public void update(String actionId, ActionDefinitionDTO actionDefinitionDTO) {
        Optional<ActionDocument> actionDocumentOptional = actionDocumentRepository.findById(actionId);
        ActionDocument actionDocument = actionDocumentOptional
                .orElseThrow(() -> new EntityNotFoundException(ACTION_NOT_FOUND_MESSAGE + actionId));
        actionDocument.setConfigurations(actionDefinitionDTO.getConfigurations());
        actionDocument.setActionStatus(ActionStatus.valueOf(actionDefinitionDTO.getActionStatus()));
        actionDocumentRepository.save(actionDocument);
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Create {argument0.getActionName()} action from action definition")
    public ActionDocument createActionDocument(ActionDefinitionDTO actionDefinition) {
        String actionName = actionDefinition.getActionName();
        List<ActionDocument> persistedActions = actionDocumentRepository.findActionByName(actionName);
        Supplier<InvalidArgumentException> exceptionSupplier = () -> new InvalidArgumentException("Action " + actionName + " already exists");
        ObjectUtils.checkThenThrow(!persistedActions.isEmpty(), exceptionSupplier);
        return actionDocumentRepository.save(ActionTransformer.fromActionDefinition(actionDefinition));
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Add new job to action {argument0}")
    public String addJobsToAction(String actionId, List<JobDefinitionDTO> jobDefinitionDTOs) {
        ActionExecutionContext actionExecutionContext = getActionExecutionContextForNewJobs(actionId, jobDefinitionDTOs);
        jobManagerService.processBulkJobs(actionExecutionContext);
        actionManagerStatistics.increaseNumberOfJobs(actionId, jobDefinitionDTOs.size());
        long numberOfPendingJobs = jobDefinitionDTOs.stream().filter(p -> {
            JobStatus jobStatus = p.getJobStatus();
            return VALID_JOB_STATUS_TO_RUN.contains(jobStatus);
        }).count();
        actionManagerStatistics.increaseNumberOfPendingJob(actionId, numberOfPendingJobs);
        long numberOfScheduleJobs = jobDefinitionDTOs.stream().filter(JobDefinitionDTO::isScheduled).count();
        actionManagerStatistics.increaseNumberOfScheduleJob(actionId, numberOfScheduleJobs);
        return actionId;
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Replay action {argument0}")
    public boolean replay(String actionId) {
        ActionExecutionContext actionExecutionContext = getActionExecutionContextForReplay(actionId);
        jobManagerService.processBulkJobs(actionExecutionContext);
        return true;
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Replay failure jobs in action {argument0}")
    public boolean replayFailure(String actionId) {
        Predicate<JobResultDocument> predicate = p -> p.getJobExecutionStatus() == JobExecutionStatus.FAILURE;
        ActionExecutionContext actionExecutionContext = getActionExecutionContextForReplay(actionId, predicate);
        jobManagerService.processBulkJobs(actionExecutionContext);
        return true;
    }


    @Override
    @Transactional
    @LoggingMonitor(description = "Replay job: {argument1} in action {argument0}")
    public boolean replayJob(String actionId, String jobId) {
        Predicate<JobResultDocument> predicate = p -> jobId.equals(p.getJobId());
        ActionExecutionContext actionExecutionContext = getActionExecutionContextForReplay(actionId, predicate);
        jobManagerService.processBulkJobs(actionExecutionContext);
        return true;
    }

    @Override
    @Transactional
    @Deprecated
    @LoggingMonitor(description = "Delete action {argument0}")
    public void delete(String actionId) {
        actionDocumentRepository.deleteById(actionId);
        jobManagerService.deleteJobsByActionId(actionId);
        actionManagerStatistics.removeActionStats(actionId);
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Soft delete action {argument0}")
    public void softDelete(String actionId) {
        ActionDocument action = findActionDocument(actionId);
        
        // Validate: Cannot soft delete if already deleted
        if (action.getActionStatus() == ActionStatus.DELETED) {
            throw new InvalidArgumentException("Action already deleted");
        }
        
        // Validate: Cannot soft delete if archived; archived actions should be restored instead
        if (action.getActionStatus() == ActionStatus.ARCHIVED) {
            throw new InvalidArgumentException("Cannot soft delete an archived action. Restore it instead.");
        }
        
        // Store previous status for restoration
        action.setPreviousStatus(action.getActionStatus());
        action.setActionStatus(ActionStatus.DELETED);
        action.setDeletedAt(System.currentTimeMillis() / 1000);
        
        // Pause all jobs
        List<JobDocument> jobs = jobDocumentRepository.findJobByActionId(actionId);
        jobs.forEach(job -> job.setJobStatus(JobStatus.PAUSED));
        jobDocumentRepository.saveAll(jobs);
        jobs.stream()
            .map(JobDocument::getHash)
            .forEach(jobManagerService::pause);
        
        actionDocumentRepository.save(action);
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Permanent delete action {argument0}")
    public void permanentDelete(String actionId) {
        ActionDocument action = findActionDocument(actionId);
        
        // Validate: Can only permanently delete if in DELETED status
        if (action.getActionStatus() != ActionStatus.DELETED) {
            throw new InvalidArgumentException(
                "Action must be in DELETED status before permanent deletion. Current status: " + action.getActionStatus()
            );
        }
        
        // Perform hard delete (existing logic)
        actionDocumentRepository.deleteById(actionId);
        jobManagerService.deleteJobsByActionId(actionId);
        actionManagerStatistics.removeActionStats(actionId);
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Archive action by id: {argument0}")
    public void archive(String actionId) {
        ActionDocument actionDocument = findActionDocument(actionId);
        List<JobDocument> jobDocuments = jobDocumentRepository.findJobByActionId(actionId);
        jobDocuments.forEach(jobDocument -> jobDocument.setJobStatus(JobStatus.ARCHIVED));
        jobDocumentRepository.saveAll(jobDocuments);

        jobDocuments.stream().map(JobDocument::getHash).forEach(jobManagerService::pause);

        // Store previous status for restoration (similar to soft delete)
        actionDocument.setPreviousStatus(actionDocument.getActionStatus());
        actionDocument.setActionStatus(ActionStatus.ARCHIVED);
        actionDocumentRepository.save(actionDocument);
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Pause action by id: {argument0}")
    public void pause(String actionId) {
        ActionDocument actionDocument = findActionDocument(actionId);
        List<JobDocument> jobDocuments = jobDocumentRepository.findJobByActionId(actionId);
        jobDocuments.forEach(jobDocument -> jobDocument.setJobStatus(JobStatus.PAUSED));
        jobDocumentRepository.saveAll(jobDocuments);

        jobDocuments.stream().map(JobDocument::getHash).forEach(jobManagerService::pause);

        actionDocument.setActionStatus(ActionStatus.PAUSED);
        actionDocumentRepository.save(actionDocument);
    }

    @Override
    @Transactional
    @Deprecated
    @LoggingMonitor(description = "Restore action {argument0}")
    public void restore(String actionId) {
        ActionDocument actionDocument = findActionDocument(actionId);
        List<JobDocumentRepository.JobIdImmutable> immutableJobIds = jobManagerService.getJobIdsByAction(actionId);
        immutableJobIds.stream().map(JobDocumentRepository.JobIdImmutable::getHash).forEach(this::resume);

        actionDocument.setActionStatus(ActionStatus.ACTIVE);
        actionDocumentRepository.save(actionDocument);
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Restore action {argument0} to target status {argument1}")
    public RestoreResponse restore(String actionId, ActionStatus targetStatus) {
        ActionDocument action = findActionDocument(actionId);
        
        // Validate: Can only restore from DELETED or ARCHIVED status
        if (action.getActionStatus() != ActionStatus.DELETED && action.getActionStatus() != ActionStatus.ARCHIVED) {
            throw new InvalidArgumentException("Action must be in DELETED or ARCHIVED status to restore. Current status: " + action.getActionStatus());
        }
        
        // Determine target status
        ActionStatus newStatus = targetStatus != null ? targetStatus : action.getPreviousStatus();
        
        if (newStatus == null || newStatus == ActionStatus.DELETED) {
            newStatus = ActionStatus.ACTIVE; // Default fallback
        }
        
        // Restore action
        action.setActionStatus(newStatus);
        action.setDeletedAt(null);
        action.setPreviousStatus(null);
        
        // Resume scheduled jobs if returning to ACTIVE
        if (newStatus == ActionStatus.ACTIVE) {
            List<JobDocument> jobs = jobDocumentRepository.findJobByActionId(actionId);
            jobs.stream()
                .filter(JobDocument::isScheduled)
                .forEach(job -> {
                    job.setJobStatus(JobStatus.ACTIVE);
                    resume(job.getHash());  // Use this.resume() instead of jobManagerService
                });
            jobDocumentRepository.saveAll(jobs);
        }
        
        actionDocumentRepository.save(action);
        
        return RestoreResponse.builder()
            .actionId(actionId)
            .actionStatus(newStatus)
            .restoredAt(System.currentTimeMillis() / 1000)
            .message("Action restored successfully")
            .build();
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Resume job {argument0}")
    public void resume(String jobHash) {
        JobDocument jobDocument = jobManagerService.getJobDocument(jobHash);
        if (!jobDocument.isScheduled()) {
            LOGGER.warn("Skip resume for job {}, resume mechanisms only support for scheduled jobs", jobDocument.getJobName());
            return;
        }
        jobDocument.setJobStatus(JobStatus.ACTIVE);
        jobDocumentRepository.save(jobDocument);
        JobResultDocument jobResultDocument = jobResultDocumentRepository.findByJobId(jobHash);
        Optional<ActionDocument> actionDocumentOptional = actionDocumentRepository.findById(jobDocument.getActionId());
        ImmutableAction actionDocument = actionDocumentOptional.orElseThrow();
        jobManagerService.processJob(jobDocument, 
                jobResultDocument, 
                actionDocument, 
                onCompletedJobCallback(jobDocument.getActionId()), 
                false);
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Exporting action: {argument0} to zip file")
    public Pair<String, byte[]> export(String actionId, ServletOutputStream responseOutputStream) {
        ActionDocument actionDocument = findActionDocument(actionId);
        LOGGER.info("Looking for job documents from {} action", actionDocument.getActionName());
        List<JobDocument> jobDocumentsByAction = jobDocumentRepository.findJobByActionId(actionId);
        List<JobDefinitionDTO> jobDefinitionDTOs = jobDocumentsByAction.stream()
                .map(JobTransformer::toJobDefinition)
                .toList();

        ActionDefinitionDTO actionDefinition = ActionTransformer.toActionDefinition(actionDocument);
        actionDefinition.setJobs(jobDefinitionDTOs);

        CheckedFunction<ActionDefinitionDTO, byte[]> zipActionFunction = zipActionDefinition();
        return Pair.of(actionDocument.getActionName(), zipActionFunction.apply(actionDefinition));
    }

    @Override
    @Transactional
    @LoggingMonitor(description = "Import new action from file")
    public String importAction(MultipartFile multipartFile) throws IOException {
        ZipInputStream zipInputStream = new ZipInputStream(multipartFile.getInputStream());
        List<Path> actionFilePaths = ZipFileUtils.getFilesFromZip(zipInputStream);
        ObjectMapper objectMapper = new ObjectMapper();
        CheckedFunction<Path, String> pathConsumer = actionFilePath -> {
            ActionDefinitionDTO actionDefinitionDTO =
                    objectMapper.readValue(actionFilePath.toFile(), ActionDefinitionDTO.class);
            return create(actionDefinitionDTO);
        };
        List<String> actionNames = actionFilePaths.stream().map(pathConsumer).toList();
        return actionNames.getFirst();
    }

    private static CheckedFunction<ActionDefinitionDTO, byte[]> zipActionDefinition() {
        ObjectMapper objectMapper = new ObjectMapper();

        return actionDefinition -> {
            LOGGER.info("Put {} action content to {}", actionDefinition.getActionName(), ACTION_CONTENT_FILE);
            String actionAsString = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(actionDefinition);
            return ZipFileUtils.zipFileContents(Map.of(ACTION_CONTENT_FILE, actionAsString));
        };
    }

    private ActionDocument findActionDocument(String actionId) {
        Optional<ActionDocument> actionDocumentOptional = actionDocumentRepository.findById(actionId);
        return actionDocumentOptional
                .orElseThrow(() -> new EntityNotFoundException(ACTION_NOT_FOUND_MESSAGE + actionId));
    }

    private CheckedFunction<ActionDocument, ActionExecutionContext> getActionExecutionContext(
            Map<String, Map<String, String>> actionJobMapping) {
        return actionDocument -> {
            String actionDocumentHash = actionDocument.getHash();
            try {
                LOGGER.info("Initial execution context for action {}", actionDocument.getActionName());
                return ActionExecutionContext.builder()
                        .actionDocument(actionDocument)
                        .jobDocumentPairs(actionJobMapping.get(actionDocumentHash))
                        .onCompletedJobCallback(onCompletedJobCallback(actionDocumentHash))
                        .build();
            } catch (Exception exception) {
                LOGGER.info("Cannot get action statistic from action id {}", actionDocumentHash, exception);
                return null;
            }
        };
    }

    private Page<ActionOverviewDTO> getSortedActionOverviews(
            Supplier<List<ActionDocument>> allDocsSupplier,
            Supplier<Page<ActionDocument>> pagedDocsSupplier,
            Pageable pageable) {
        if (!requiresInMemorySort(pageable.getSort())) {
            return getActionOverviewDTOs(pagedDocsSupplier.get());
        }
        Comparator<ActionOverviewDTO> comparator = buildActionComparator(pageable.getSort());
        List<ActionOverviewDTO> dtos = allDocsSupplier.get().stream()
                .map(this::toActionOverviewDTO)
                .sorted(comparator)
                .toList();
        if (pageable.isUnpaged() || dtos.isEmpty()) {
            return new PageImpl<>(dtos, pageable, dtos.size());
        }
        int start = (int) Math.min(pageable.getOffset(), dtos.size());
        int end = Math.min(start + pageable.getPageSize(), dtos.size());
        return new PageImpl<>(dtos.subList(start, end), pageable, dtos.size());
    }

    private static boolean requiresInMemorySort(Sort sort) {
        if (sort.isUnsorted()) {
            return false;
        }
        return sort.stream().anyMatch(order -> IN_MEMORY_SORT_PROPERTIES.contains(order.getProperty()));
    }

    private static Comparator<ActionOverviewDTO> buildActionComparator(Sort sort) {
        Comparator<ActionOverviewDTO> combined = null;
        for (Sort.Order order : sort) {
            Comparator<ActionOverviewDTO> fieldComparator = ACTION_OVERVIEW_COMPARATORS.get(order.getProperty());
            if (fieldComparator == null) {
                continue;
            }
            if (order.isDescending()) {
                fieldComparator = fieldComparator.reversed();
            }
            combined = (combined == null) ? fieldComparator : combined.thenComparing(fieldComparator);
        }
        return (combined != null) ? combined : (a, b) -> 0;
    }

    private Page<ActionOverviewDTO> getActionOverviewDTOs(Page<ActionDocument> actionDocuments) {
        return actionDocuments.map(this::toActionOverviewDTO);
    }

    private ActionOverviewDTO toActionOverviewDTO(ActionDocument actionDocument) {
        String actionId = actionDocument.getHash();
        ActionStatistics actionStatistics = actionManagerStatistics.getActionStats(actionId);
        long numberOfJobs = actionStatistics.getNumberOfJobs().get();
        long numberOfFailureJobs = actionStatistics.getNumberOfFailureJobs().get();
        long numberOfSuccessJobs = actionStatistics.getNumberOfSuccessJobs().get();
        long numberOfScheduleJobs = actionStatistics.getNumberOfScheduleJobs().get();
        long numberOfPendingJobs = actionStatistics.getNumberOfPendingJobs().get();

        return ActionOverviewDTO.builder()
                .name(actionDocument.getActionName())
                .hash(actionId)
                .actionStatus(actionDocument.getActionStatus().name())
                .numberOfScheduleJobs(numberOfScheduleJobs)
                .numberOfFailureJobs(numberOfFailureJobs)
                .numberOfSuccessJobs(numberOfSuccessJobs)
                .numberOfPendingJobs(numberOfPendingJobs)
                .numberOfJobs(numberOfJobs)
                .isFavorite(actionDocument.isFavorite())
                .createdAt(actionDocument.getCreatedAt())
                .build();
    }

    private ActionExecutionContext getActionExecutionContextForNewJobs(String actionId,
                                                                       List<JobDefinitionDTO> jobDefinitionDTOs) {
        ActionDocument actionDocument = findActionDocument(actionId);
        Map<String, String> jobDocumentPairs = getJobDocumentPairs(jobDefinitionDTOs, actionDocument);
        LOGGER.info("getActionExecutionContextForNewJobs: jobDocumentPairs - {}", jobDocumentPairs);

        long scheduledJobIncreases = jobDefinitionDTOs.stream().filter(JobDefinitionDTO::isScheduled).count();
        actionManagerStatistics.increaseNumberOfScheduleJob(actionId, scheduledJobIncreases);
        actionManagerStatistics.increaseNumberOfJobs(actionId, jobDefinitionDTOs.size());

        BiCheckedConsumer<JobExecutionStatus, JobExecutionStatus> onCompletedJobCallback = onCompletedJobCallback(actionId);
        return ActionExecutionContext.builder()
                .actionDocument(actionDocument)
                .jobDocumentPairs(jobDocumentPairs)
                .onCompletedJobCallback(onCompletedJobCallback)
                .build();
    }

    private Map<String, String> getJobDocumentPairs(List<JobDefinitionDTO> jobDefinitionDTOs,
                                                    ActionDocument actionDocument) {
        return jobDefinitionDTOs.stream()
                .map(p -> jobManagerService.initialJobs(p, actionDocument.getHash()))
                .collect(Collectors.toMap(Pair::getKey, Pair::getValue));
    }


    private ActionExecutionContext getActionExecutionContextForReplay(String actionId, Predicate<JobResultDocument> predicate) {
        ActionDocument actionDocument = findActionDocument(actionId);
        Map<String, String> failureJobs = jobManagerService.getJobsFromAction(actionId, predicate);
        BiCheckedConsumer<JobExecutionStatus, JobExecutionStatus> onCompletedJobCallback = onCompletedJobCallback(actionId);
        return ActionExecutionContext.builder()
                .actionDocument(actionDocument)
                .jobDocumentPairs(failureJobs)
                .onCompletedJobCallback(onCompletedJobCallback)
                .isRelayAction(true)
                .build();
    }

    private ActionExecutionContext getActionExecutionContextForReplay(String actionId) {
        ActionDocument actionDocument = findActionDocument(actionId);

        Map<String, String> jobDocumentPairs = jobManagerService.getEnabledOnetimeJobs(actionId);
        Map<String, String> scheduledJobDocumentPairs = jobManagerService.getEnabledScheduledJobs(actionId);

        BiCheckedConsumer<JobExecutionStatus, JobExecutionStatus> onCompletedJobCallback = onCompletedJobCallback(actionId);
        Map<String, String> jobDocumentProcessPairs = new HashMap<>(jobDocumentPairs);
        jobDocumentProcessPairs.putAll(scheduledJobDocumentPairs);
        return ActionExecutionContext.builder()
                .actionDocument(actionDocument)
                .jobDocumentPairs(jobDocumentProcessPairs)
                .onCompletedJobCallback(onCompletedJobCallback)
                .isRelayAction(true)
                .build();
    }

    private ActionExecutionContext getActionExecutionContextForCreate(
            ActionDefinitionDTO actionDefinition,
            ActionDocument actionDocument) {

        List<JobDefinitionDTO> definitionJobs = actionDefinition.getJobs();
        Map<String, String> jobDocumentPairs = getJobDocumentPairs(definitionJobs, actionDocument);
        LOGGER.info("getActionExecutionContextForCreate: jobDocumentPairs - {}", jobDocumentPairs);

        BiCheckedConsumer<JobExecutionStatus, JobExecutionStatus> onCompletedJobCallback =
                onCompletedJobCallback(actionDocument.getHash());

        return ActionExecutionContext.builder()
                .actionDocument(actionDocument)
                .jobDocumentPairs(jobDocumentPairs)
                .onCompletedJobCallback(onCompletedJobCallback)
                .build();
    }


    private BiCheckedConsumer<JobExecutionStatus, JobExecutionStatus> onCompletedJobCallback(String actionId) {
        return (prevJobStatus, currentJobStatus) -> {
            LOGGER.info("Prev status: {} -> Next status: {}", prevJobStatus, currentJobStatus);
            Optional<BiCheckedConsumer<ActionManagerStatistics, String>> jobStatusProcessorOptional = JOB_STATUS_COUNTER_PROCESSOR
                    .entrySet()
                    .stream()
                    .filter(p -> p.getKey().test(prevJobStatus, currentJobStatus))
                    .map(Entry::getValue)
                    .findFirst();

            if (jobStatusProcessorOptional.isEmpty()) {
                LOGGER.warn("Missing job status count processor for prev: {} - next: {} statuses", prevJobStatus, currentJobStatus);
                return;
            }
            jobStatusProcessorOptional.get().accept(actionManagerStatistics, actionId);
        };
    }
}
