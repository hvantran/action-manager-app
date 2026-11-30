package com.hoatv.action.manager.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(value = JsonInclude.Include.NON_NULL)
public class JobExecutionHistoryDTO {

    @JsonProperty("hash")
    private String hash;

    @JsonProperty("jobId")
    private String jobId;

    @JsonProperty("actionId")
    private String actionId;

    @JsonProperty("state")
    private String state;

    @JsonProperty("executionStatus")
    private String executionStatus;

    @JsonProperty("output")
    private String output;

    @JsonProperty("failureNotes")
    private String failureNotes;

    @JsonProperty("startedAt")
    private long startedAt;

    @JsonProperty("endedAt")
    private long endedAt;

    @JsonProperty("elapsedTime")
    private String elapsedTime;

    @JsonProperty("elapsedTimeMs")
    private long elapsedTimeMs;

    @JsonProperty("createdAt")
    private long createdAt;

    @JsonProperty("updatedAt")
    private long updatedAt;
}
