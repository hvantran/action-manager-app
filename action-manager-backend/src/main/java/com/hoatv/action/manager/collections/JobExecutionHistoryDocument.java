package com.hoatv.action.manager.collections;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.FieldNameConstants;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.UUID;

@Document("jobs-execution-history")
@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@FieldNameConstants
@AllArgsConstructor
public class JobExecutionHistoryDocument {

    @Id
    @Builder.Default
    private String hash = UUID.randomUUID().toString();

    @Indexed
    private String jobId;

    @Indexed
    private String actionId;

    private JobState jobState;

    private JobExecutionStatus jobExecutionStatus;

    private String output;

    private String failureNotes;

    private long startedAt;

    private long endedAt;

    private long elapsedTime;

    private long createdAt;

    private long updatedAt;
}
