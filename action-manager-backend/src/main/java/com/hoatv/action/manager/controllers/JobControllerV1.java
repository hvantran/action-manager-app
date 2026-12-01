package com.hoatv.action.manager.controllers;


import com.hoatv.action.manager.api.ActionManagerService;
import com.hoatv.action.manager.api.JobManagerService;
import com.hoatv.action.manager.collections.JobDocument;
import com.hoatv.action.manager.collections.JobExecutionHistoryDocument;
import com.hoatv.action.manager.collections.JobExecutionStatus;
import com.hoatv.action.manager.dtos.ActionDefinitionDTO;
import com.hoatv.action.manager.dtos.JobDefinitionDTO;
import com.hoatv.action.manager.dtos.JobDetailDTO;
import com.hoatv.action.manager.dtos.JobExecutionHistoryDTO;
import com.hoatv.action.manager.dtos.JobOverviewDTO;
import com.hoatv.action.manager.dtos.PageResponseDTO;
import com.hoatv.springboot.common.validation.ValueOfEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.hoatv.fwk.common.exceptions.InvalidArgumentException;

@RestController
@RequestMapping(value = "/v1/jobs", produces = MediaType.APPLICATION_JSON_VALUE)
public class JobControllerV1 {

    private final JobManagerService jobManagerService;
    private final ActionManagerService actionManagerService;

    @Autowired
    public JobControllerV1(JobManagerService jobManagerService, ActionManagerService actionManagerService) {
        this.jobManagerService = jobManagerService;
        this.actionManagerService = actionManagerService;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ACTION_VIEWER', 'ACTION_MANAGER', 'ADMIN')")
    public ResponseEntity<Object> getJobs(@RequestParam("pageIndex") @Min(0) int pageIndex,
                                     @RequestParam("pageSize") @Min(0) int pageSize,
                                     @RequestParam(value = "status", required = false) 
                                     @ValueOfEnum(JobExecutionStatus.class) String status) {
        Sort defaultSorting = Sort.by(Sort.Order.desc(JobDocument.Fields.createdAt));
        PageRequest pageRequest = PageRequest.of(pageIndex, pageSize, defaultSorting);
        
        JobExecutionStatus statusFilter = status != null 
            ? JobExecutionStatus.valueOf(status.toUpperCase()) 
            : null;
        
        Page<JobOverviewDTO> actionResults = jobManagerService.getOverviewJobs(pageRequest, statusFilter);
        return ResponseEntity.ok(new PageResponseDTO<>(actionResults));
    }

    @PutMapping(path = "/{jobId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ACTION_MANAGER', 'ADMIN')")
    public ResponseEntity<Object> updateJob(@PathVariable("jobId") String hash,
                                       @RequestBody @Valid JobDefinitionDTO jobDefinitionDTO) {
        jobManagerService.update(hash, jobDefinitionDTO);
        return ResponseEntity.ok(Map.of("uuid", hash));
    }

    @GetMapping(path = "/{jobId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ACTION_VIEWER', 'ACTION_MANAGER', 'ADMIN')")
    public ResponseEntity<Object> getJobById(@PathVariable("jobId") String jobId) {
        JobDetailDTO jobDetailDTO = jobManagerService.getJobDetails(jobId);
        return ResponseEntity.ok(jobDetailDTO);
    }

    @GetMapping(path = "/cron-preview", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> getCronPreview(
            @RequestParam("expression") String expression,
            @RequestParam(value = "timezone", required = false) String timezone) {
        String normalizedTimezone = timezone == null || timezone.isBlank() ? "UTC" : timezone.trim();
        CronExpression cronExpression;
        ZoneId zoneId;
        try {
            cronExpression = CronExpression.parse(expression);
            zoneId = ZoneId.of(normalizedTimezone);
        } catch (IllegalArgumentException exception) {
            throw new InvalidArgumentException("Invalid cron expression or timezone: " + exception.getMessage());
        }

        ZonedDateTime next = ZonedDateTime.now(zoneId);
        List<String> nextExecutions = new ArrayList<>();
        for (int index = 0; index < 5; index++) {
            ZonedDateTime execution = cronExpression.next(next);
            if (execution == null) {
                break;
            }
            nextExecutions.add(execution.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
            next = execution;
        }
        return ResponseEntity.ok(Map.of(
                "timezone", normalizedTimezone,
                "nextExecutions", nextExecutions
        ));
    }

    @GetMapping(path = "/{jobId}/executions", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ACTION_VIEWER', 'ACTION_MANAGER', 'ADMIN')")
    public ResponseEntity<Object> getJobExecutions(
            @PathVariable("jobId") String jobId,
            @RequestParam(value = "pageIndex", defaultValue = "0") @Min(0) int pageIndex,
            @RequestParam(value = "pageSize", defaultValue = "10") @Min(1) int pageSize) {
        Sort defaultSorting = Sort.by(Sort.Order.desc(JobExecutionHistoryDocument.Fields.startedAt));
        PageRequest pageRequest = PageRequest.of(pageIndex, pageSize, defaultSorting);
        Page<JobExecutionHistoryDTO> executions = jobManagerService.getJobExecutions(jobId, pageRequest);
        return ResponseEntity.ok(new PageResponseDTO<>(executions));
    }

    @PostMapping(path = "/validations", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> validate(@RequestBody @Valid JobDefinitionDTO jobDefinitionDTO,
                                         @RequestParam("actionId") String actionId) {
        Optional<ActionDefinitionDTO> actionOptional = actionManagerService.getActionById(actionId);
        return ResponseEntity.ok(jobManagerService.processNonePersistenceJob(jobDefinitionDTO, actionOptional.orElseThrow()));
    }

    @PutMapping(path = "/{jobId}/pause", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> pauseJob(@PathVariable("jobId") String jobId) {
        jobManagerService.pause(jobId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping(path = "/{jobId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> delete(@PathVariable("jobId") String jobId) {
        jobManagerService.delete(jobId);
        return ResponseEntity.noContent().build();
    }
}
