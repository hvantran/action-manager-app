package com.hoatv.action.manager.controllers;


import com.hoatv.action.manager.api.ActionManagerService;
import com.hoatv.action.manager.api.JobManagerService;
import com.hoatv.action.manager.collections.ActionDocument;
import com.hoatv.action.manager.collections.ActionStatus;
import com.hoatv.action.manager.collections.JobDocument;
import com.hoatv.action.manager.dtos.ActionDefinitionDTO;
import com.hoatv.action.manager.dtos.ActionOverviewDTO;
import com.hoatv.action.manager.dtos.JobDefinitionDTO;
import com.hoatv.action.manager.dtos.JobOverviewDTO;
import com.hoatv.action.manager.dtos.PageResponseDTO;
import com.hoatv.action.manager.dtos.RestoreRequest;
import com.hoatv.action.manager.dtos.RestoreResponse;
import com.hoatv.action.manager.dtos.SoftDeleteResponse;
import com.hoatv.fwk.common.exceptions.EntityNotFoundException;
import com.hoatv.fwk.common.ultilities.Pair;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping(value = "/v1/actions", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Actions", description = "APIs for managing actions and action search")
public class ActionControllerV1 {

    
    private final ActionManagerService actionManagerService;

    private final JobManagerService jobManagerService;

    public ActionControllerV1(ActionManagerService actionManagerService, JobManagerService jobManagerService) {
        this.actionManagerService = actionManagerService;
        this.jobManagerService = jobManagerService;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ACTION_MANAGER', 'ADMIN')")
    public ResponseEntity<Object> executeAction(@RequestBody @Valid ActionDefinitionDTO actionDefinition) {
        String actionId = actionManagerService.create(actionDefinition);
        return ResponseEntity.ok(Map.of("actionId", actionId));
    }

    @PostMapping(value = "/{actionId}/jobs", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ACTION_MANAGER', 'ADMIN')")
    public ResponseEntity<Object> addNewJobs(@PathVariable("actionId") String hash,
                                             @RequestBody @Valid List<JobDefinitionDTO> jobDefinitionDTOs) {
        String actionId = actionManagerService.addJobsToAction(hash, jobDefinitionDTOs);
        return ResponseEntity.ok(Map.of("actionId", actionId));
    }

    private static final Map<String, String> ACTION_SORT_FIELDS = Map.of(
            "name", ActionDocument.Fields.actionName,
            "status", ActionDocument.Fields.actionStatus,
            "createdAt", ActionDocument.Fields.createdAt,
            "isFavorite", ActionDocument.Fields.isFavorite,
            "numberOfJobs", "numberOfJobs",
            "numberOfSuccessJobs", "numberOfSuccessJobs",
            "numberOfFailureJobs", "numberOfFailureJobs",
            "numberOfPendingJobs", "numberOfPendingJobs",
            "numberOfScheduleJobs", "numberOfScheduleJobs"
    );

    private static Sort resolveActionSort(String orderBy) {
        Sort defaultSort = Sort.by(
                Sort.Order.asc(ActionDocument.Fields.actionStatus),
                Sort.Order.desc(ActionDocument.Fields.isFavorite),
                Sort.Order.desc(ActionDocument.Fields.createdAt)
        );
        if (orderBy == null || orderBy.isBlank()) {
            return defaultSort;
        }
        boolean descending = orderBy.startsWith("-");
        String rawField = descending ? orderBy.substring(1) : orderBy;
        String targetField = ACTION_SORT_FIELDS.get(rawField);
        if (targetField == null) {
            return defaultSort;
        }
        Sort.Order primary = descending ? Sort.Order.desc(targetField) : Sort.Order.asc(targetField);
        if (ActionDocument.Fields.actionStatus.equals(targetField)) {
            return Sort.by(
                    primary,
                    Sort.Order.desc(ActionDocument.Fields.isFavorite),
                    Sort.Order.desc(ActionDocument.Fields.createdAt)
            );
        }
        return Sort.by(primary);
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ACTION_VIEWER', 'ACTION_MANAGER', 'ADMIN')")
    public ResponseEntity<Object> getActions(
            @RequestParam("pageIndex") @Min(0) int pageIndex,
            @RequestParam("pageSize") @Min(0) int pageSize,
            @RequestParam(value = "orderBy", required = false) String orderBy,
            @RequestParam(value = "status", required = false) String status) {

        Sort sorting = resolveActionSort(orderBy);
        
        List<ActionStatus> statuses;
        if (status != null && !status.isEmpty()) {
            // Filter by specific status
            try {
                statuses = List.of(ActionStatus.valueOf(status.toUpperCase()));
            } catch (IllegalArgumentException e) {
                // If invalid status, return 400 Bad Request with a clear message
                return ResponseEntity.badRequest().body(
                        Map.of(
                                "error", "Invalid status value: " + status,
                                "allowedStatuses", List.of(
                                        ActionStatus.INITIAL,
                                        ActionStatus.PAUSED,
                                        ActionStatus.ACTIVE,
                                        ActionStatus.DELETED,
                                        ActionStatus.ARCHIVED
                                )
                        )
                );
            }
        } else {
            // Return all statuses
            statuses = List.of(
                ActionStatus.INITIAL, ActionStatus.PAUSED, ActionStatus.ACTIVE, ActionStatus.DELETED, ActionStatus.ARCHIVED);
        }
        
        Page<ActionOverviewDTO> actionResults =
                actionManagerService.getActions(statuses, PageRequest.of(pageIndex, pageSize, sorting));
        return ResponseEntity.ok(new PageResponseDTO<>(actionResults));
    }

    @GetMapping(value = "/trash", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> getActionInTrash(
            @RequestParam("pageIndex") @Min(0) int pageIndex,
            @RequestParam("pageSize") @Min(0) int pageSize,
            @RequestParam(value = "orderBy", required = false) String orderBy) {

        Sort sorting = resolveActionSort(orderBy);
        List<ActionStatus> statuses = List.of(ActionStatus.ARCHIVED);
        Page<ActionOverviewDTO> actionResults =
                actionManagerService.getActions(statuses, PageRequest.of(pageIndex, pageSize, sorting));
        return ResponseEntity.ok(new PageResponseDTO<>(actionResults));
    }

    @PreAuthorize("hasAnyRole('ACTION_VIEWER', 'ACTION_MANAGER', 'ADMIN')")
    @GetMapping(value = "/{actionId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> getActionDetail(@PathVariable("actionId") String hash) {
        Optional<ActionDefinitionDTO> actionResult = actionManagerService.getActionById(hash);
        ActionDefinitionDTO actionDefinitionDTO = actionResult
                .orElseThrow(() -> new EntityNotFoundException("Cannot find action ID: " + hash));
        return ResponseEntity.ok(actionDefinitionDTO);
    }

    @PreAuthorize("hasAnyRole('ACTION_MANAGER', 'ADMIN')")
    @PatchMapping(value = "/{actionId}/favorite", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> setFavoriteActionValue(@PathVariable("actionId") String hash,
                                                         @RequestParam("isFavorite") boolean isFavorite) {
        ActionDefinitionDTO actionResult = actionManagerService.setFavorite(hash, isFavorite);
        return ResponseEntity.ok(actionResult);
    }

    @PostMapping(value = "/{actionId}/replays", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> replayAction(@PathVariable("actionId") String hash) {
        boolean isReplaySuccess = actionManagerService.replay(hash);
        return ResponseEntity.ok(Map.of("status", isReplaySuccess));
    }

    @PostMapping(value = "/{actionId}/failure-replays", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> replayFailures(@PathVariable("actionId") String hash) {
        boolean isReplaySuccess = actionManagerService.replayFailure(hash);
        return ResponseEntity.ok(Map.of("status", isReplaySuccess));
    }

    @PostMapping(value = "/{actionId}/jobs/{jobId}/replays", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> replayJob(@PathVariable("actionId") String actionId,
                                            @PathVariable("jobId") String jobId) {
        boolean isReplaySuccess = actionManagerService.replayJob(actionId, jobId);
        return ResponseEntity.ok(Map.of("status", isReplaySuccess));
    }
    @PreAuthorize("hasRole('ADMIN')")
    
    @DeleteMapping(value = "/{actionId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> deleteAction(@PathVariable("actionId") String hash,
                                              @RequestParam(value = "permanent", required = false, defaultValue = "false") boolean permanent) {
        if (permanent) {
            actionManagerService.permanentDelete(hash);
        } else {
            actionManagerService.softDelete(hash);
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/search", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ACTION_VIEWER', 'ACTION_MANAGER', 'ADMIN')")
        @Operation(summary = "Search actions by name or description")
        @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Search results returned successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid search request"),
            @ApiResponse(responseCode = "403", description = "Access denied")
        })
    public ResponseEntity<Object> getActions(
            @Parameter(description = "Search query between 2 and 255 characters")
            @RequestParam("search") 
            @Size(min = 2, max = 255, message = "Search query must be between 2 and 255 characters") 
            String search,
            @Parameter(description = "Zero-based page index")
            @RequestParam("pageIndex") @Min(0) int pageIndex,
            @Parameter(description = "Page size")
            @RequestParam("pageSize") @Min(0) int pageSize,
            @RequestParam(value = "orderBy", required = false) String orderBy) {

        Sort sorting = resolveActionSort(orderBy);
        Page<ActionOverviewDTO> actionResults =
                actionManagerService.search(search, PageRequest.of(pageIndex, pageSize, sorting));
        return ResponseEntity.ok(new PageResponseDTO<>(actionResults));
    }

    private static final Map<String, String> JOB_SORT_FIELDS = Map.of(
            "name", JobDocument.Fields.jobName,
            "status", JobDocument.Fields.jobStatus,
            "isSchedule", JobDocument.Fields.isScheduled,
            "startedAt", JobDocument.Fields.createdAt,
            "updatedAt", JobDocument.Fields.updatedAt,
            "createdAt", JobDocument.Fields.createdAt
    );

    private static Sort resolveJobSort(String orderBy) {
        if (orderBy == null || orderBy.isBlank()) {
            return Sort.by(Sort.Order.desc(JobDocument.Fields.createdAt));
        }
        boolean descending = orderBy.startsWith("-");
        String rawField = descending ? orderBy.substring(1) : orderBy;
        String targetField = JOB_SORT_FIELDS.get(rawField);
        if (targetField == null) {
            return Sort.by(Sort.Order.desc(JobDocument.Fields.createdAt));
        }
        return descending ? Sort.by(Sort.Order.desc(targetField)) : Sort.by(Sort.Order.asc(targetField));
    }

    @GetMapping(value = "/{actionId}/jobs", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> getJobsFromAction(@PathVariable("actionId") String actionId,
                                                    @RequestParam("pageIndex") @Min(0) int pageIndex,
                                                    @RequestParam("pageSize") @Min(0) int pageSize,
                                                    @RequestParam(value = "orderBy", required = false) String orderBy,
                                                    @RequestParam(value = "searchText", required = false, defaultValue = "") String searchText) {

        Sort sorting = resolveJobSort(orderBy);
        String actualSearchText = searchText.isEmpty() ? null : searchText;
        Page<JobOverviewDTO> actionResults =
                jobManagerService.getJobsFromAction(actionId, PageRequest.of(pageIndex, pageSize, sorting), actualSearchText);
        return ResponseEntity.ok(new PageResponseDTO<>(actionResults));
    }

    @PreAuthorize("hasAnyRole('ACTION_MANAGER', 'ADMIN')")
    @PutMapping(path = "/{actionId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> update(@PathVariable("actionId") String actionId, @RequestBody ActionDefinitionDTO actionDefinitionDTO) {
        actionManagerService.update(actionId, actionDefinitionDTO);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(path = "/validations", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> validate(@RequestBody @Valid ActionDefinitionDTO actionDefinition) {
        actionManagerService.dryRun(actionDefinition);
        return ResponseEntity.noContent().build();
    }

    @PutMapping(path = "/{actionId}/archive", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> archive(@PathVariable("actionId") String actionId) {
        actionManagerService.archive(actionId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping(path = "/{actionId}/pause", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> pause(@PathVariable("actionId") String actionId) {
        actionManagerService.pause(actionId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping(path = "/{actionId}/restore", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> restore(@PathVariable("actionId") String actionId, 
                                         @RequestBody(required = false) RestoreRequest request) {
        ActionStatus targetStatus = request != null ? request.getTargetStatus() : null;
        RestoreResponse response = actionManagerService.restore(actionId, targetStatus);
        return ResponseEntity.ok(response);
    }

    @PutMapping(path = "/{actionId}/jobs/{jobHash}/resume", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> resumeJob(@PathVariable("actionId") String actionId, @PathVariable("jobHash") String jobId) {
        actionManagerService.resume(jobId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(path = "/{actionId}/export")
    public ResponseEntity<Object> export(@PathVariable("actionId") String actionId, HttpServletResponse response) throws IOException {
        Pair<String, byte[]> outputStreamPair = actionManagerService.export(actionId, response.getOutputStream());
        LocalDate localDate = LocalDate.now();
        String fileName = outputStreamPair.getKey().concat("-").concat(localDate.format(DateTimeFormatter.ISO_DATE));
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment;filename=\"" + fileName + ".zip\"")
                .header("Content-Type", "application/octet-stream")
                .body(outputStreamPair.getValue());
    }

    @PostMapping(path = "/import", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> importAction(@RequestParam(value = "file") Object multipartFile) throws IOException {
        String actionName = actionManagerService.importAction((MultipartFile) multipartFile);
        return ResponseEntity.ok(Map.of("name", actionName));
    }
}
