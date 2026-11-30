package com.hoatv.action.manager.services;

import com.hoatv.action.manager.api.JobManagerService;
import com.hoatv.action.manager.collections.ActionDocument;
import com.hoatv.action.manager.collections.ActionStatus;
import com.hoatv.action.manager.dtos.ActionOverviewDTO;
import com.hoatv.action.manager.repositories.ActionDocumentRepository;
import com.hoatv.action.manager.repositories.ActionDocumentRepositoryImpl;
import com.hoatv.action.manager.repositories.JobDocumentRepository;
import com.hoatv.action.manager.repositories.JobExecutionResultDocumentRepository;
import com.hoatv.action.manager.services.ActionManagerStatistics.ActionStatistics;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActionManagerServiceOrderingTest {

    @Mock
    private ActionDocumentRepository actionDocumentRepository;

    @Mock
    private JobDocumentRepository jobDocumentRepository;

    @Mock
    private JobExecutionResultDocumentRepository jobResultDocumentRepository;

    @Mock
    private JobManagerService jobManagerService;

    @Mock
    private ActionManagerStatistics actionManagerStatistics;

    @Mock
    private MongoTemplate mongoTemplate;

    @InjectMocks
    private ActionManagerServiceImpl actionManagerService;

    private ActionDocument buildDoc(String hash, String name, ActionStatus status) {
        return ActionDocument.builder()
                .hash(hash)
                .actionName(name)
                .actionStatus(status)
                .createdAt(100L)
                .build();
    }

    private ActionStatistics buildStats() {
        return new ActionStatistics(
                new AtomicLong(1),
                new AtomicLong(0),
                new AtomicLong(1),
                new AtomicLong(0),
                new AtomicLong(0)
        );
    }

    @Test
    void shouldUseMongoAggregationWithStatusPriorityWhenSortingByStatus() {
        ActionDocumentRepositoryImpl repository = new ActionDocumentRepositoryImpl(mongoTemplate);
        List<ActionDocument> docs = List.of(
                buildDoc("h-act", "Active Action", ActionStatus.ACTIVE),
                buildDoc("h-pause", "Paused Action", ActionStatus.PAUSED),
                buildDoc("h-arch", "Archived Action", ActionStatus.ARCHIVED)
        );
        AggregationResults<ActionDocument> aggregationResults = new AggregationResults<>(docs, new Document());
        when(mongoTemplate.aggregate(any(Aggregation.class), eq(ActionDocument.class), eq(ActionDocument.class)))
                .thenReturn(aggregationResults);

        PageRequest pageRequest = PageRequest.of(0, 10, Sort.by(
                Sort.Order.asc(ActionDocument.Fields.actionStatus),
                Sort.Order.desc(ActionDocument.Fields.isFavorite),
                Sort.Order.desc(ActionDocument.Fields.createdAt)
        ));

        Page<ActionDocument> result = repository.findByActionStatusInSorted(
                List.of(ActionStatus.ACTIVE, ActionStatus.PAUSED, ActionStatus.ARCHIVED),
                pageRequest
        );

        assertEquals(3, result.getTotalElements());
        ArgumentCaptor<Aggregation> aggCaptor = ArgumentCaptor.forClass(Aggregation.class);
        verify(mongoTemplate).aggregate(aggCaptor.capture(), eq(ActionDocument.class), eq(ActionDocument.class));
        String pipelineJson = aggCaptor.getValue().toString();
        assertTrue(pipelineJson.contains("statusPriority"));
        assertTrue(pipelineJson.contains("$switch"));
    }

    @Test
    void shouldUseMongoQueryWhenSortingByNameOrCreatedAt() {
        ActionDocumentRepositoryImpl repository = new ActionDocumentRepositoryImpl(mongoTemplate);
        ActionDocument doc = buildDoc("h-1", "Alpha", ActionStatus.ACTIVE);
        when(mongoTemplate.find(any(Query.class), eq(ActionDocument.class))).thenReturn(List.of(doc));

        PageRequest pageRequest = PageRequest.of(0, 10, Sort.by(Sort.Order.asc(ActionDocument.Fields.actionName)));
        Page<ActionDocument> result = repository.findByActionStatusInSorted(List.of(ActionStatus.ACTIVE), pageRequest);

        assertEquals(1, result.getTotalElements());
        verify(mongoTemplate).find(any(Query.class), eq(ActionDocument.class));
    }

    @Test
    void shouldDelegateGetActionsToSortedRepositoryMethod() {
        ActionDocument doc = buildDoc("h-1", "Alpha", ActionStatus.ACTIVE);
        PageRequest pageRequest = PageRequest.of(0, 10, Sort.by(Sort.Order.asc(ActionDocument.Fields.actionStatus)));
        when(actionDocumentRepository.findByActionStatusInSorted(anyList(), eq(pageRequest)))
                .thenReturn(new PageImpl<>(List.of(doc), pageRequest, 1));
        when(actionManagerStatistics.getActionStats("h-1")).thenReturn(buildStats());

        Page<ActionOverviewDTO> result = actionManagerService.getActions(List.of(ActionStatus.ACTIVE), pageRequest);

        assertEquals(1, result.getTotalElements());
        verify(actionDocumentRepository).findByActionStatusInSorted(anyList(), eq(pageRequest));
    }
}
