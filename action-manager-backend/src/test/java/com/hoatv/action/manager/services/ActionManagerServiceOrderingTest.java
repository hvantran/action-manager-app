package com.hoatv.action.manager.services;

import com.hoatv.action.manager.api.JobManagerService;
import com.hoatv.action.manager.collections.ActionDocument;
import com.hoatv.action.manager.collections.ActionStatus;
import com.hoatv.action.manager.dtos.ActionOverviewDTO;
import com.hoatv.action.manager.repositories.ActionDocumentRepository;
import com.hoatv.action.manager.repositories.JobDocumentRepository;
import com.hoatv.action.manager.repositories.JobExecutionResultDocumentRepository;
import com.hoatv.action.manager.services.ActionManagerStatistics.ActionStatistics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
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

    @InjectMocks
    private ActionManagerServiceImpl actionManagerService;

    private ActionDocument buildDoc(String hash, String name, ActionStatus status, boolean favorite, long createdAt) {
        return ActionDocument.builder()
                .hash(hash)
                .actionName(name)
                .actionStatus(status)
                .isFavorite(favorite)
                .createdAt(createdAt)
                .build();
    }

    private ActionStatistics buildStats(long jobs, long success, long failure, long pending) {
        return new ActionStatistics(
                new AtomicLong(jobs),
                new AtomicLong(failure),
                new AtomicLong(success),
                new AtomicLong(0),
                new AtomicLong(pending)
        );
    }

    @Test
    void shouldOrderActionsByCustomStatusOrder_ActivePausedArchived() {
        List<ActionDocument> docs = List.of(
                buildDoc("h-arch", "Archived Action", ActionStatus.ARCHIVED, false, 300L),
                buildDoc("h-pause", "Paused Action", ActionStatus.PAUSED, false, 200L),
                buildDoc("h-act", "Active Action", ActionStatus.ACTIVE, false, 100L),
                buildDoc("h-init", "Initial Action", ActionStatus.INITIAL, false, 400L)
        );
        when(actionDocumentRepository.findByActionStatusIn(anyList())).thenReturn(docs);
        when(actionManagerStatistics.getActionStats(any())).thenReturn(buildStats(1, 1, 0, 0));

        PageRequest pageRequest = PageRequest.of(0, 10, Sort.by(
                Sort.Order.asc(ActionDocument.Fields.actionStatus),
                Sort.Order.desc(ActionDocument.Fields.isFavorite),
                Sort.Order.desc(ActionDocument.Fields.createdAt)
        ));

        Page<ActionOverviewDTO> result = actionManagerService.getActions(
                List.of(ActionStatus.INITIAL, ActionStatus.PAUSED, ActionStatus.ACTIVE, ActionStatus.ARCHIVED),
                pageRequest
        );

        assertEquals(List.of("ACTIVE", "PAUSED", "ARCHIVED", "INITIAL"),
                result.getContent().stream().map(ActionOverviewDTO::getActionStatus).toList());
    }

    @Test
    void shouldOrderActionsByComputedFailureCountDescending() {
        List<ActionDocument> docs = List.of(
                buildDoc("h-1", "Low Failures", ActionStatus.ACTIVE, false, 100L),
                buildDoc("h-2", "High Failures", ActionStatus.ACTIVE, false, 200L),
                buildDoc("h-3", "Mid Failures", ActionStatus.PAUSED, false, 300L)
        );
        when(actionDocumentRepository.findByActionStatusIn(anyList())).thenReturn(docs);
        when(actionManagerStatistics.getActionStats("h-1")).thenReturn(buildStats(5, 4, 1, 0));
        when(actionManagerStatistics.getActionStats("h-2")).thenReturn(buildStats(10, 2, 8, 0));
        when(actionManagerStatistics.getActionStats("h-3")).thenReturn(buildStats(6, 3, 3, 0));

        PageRequest pageRequest = PageRequest.of(0, 2, Sort.by(Sort.Order.desc("numberOfFailureJobs")));

        Page<ActionOverviewDTO> result = actionManagerService.getActions(
                List.of(ActionStatus.ACTIVE, ActionStatus.PAUSED),
                pageRequest
        );

        assertEquals(3, result.getTotalElements());
        assertEquals(List.of("h-2", "h-3"),
                result.getContent().stream().map(ActionOverviewDTO::getHash).toList());
    }

    @Test
    void shouldDelegateToPagedRepositoryWhenSortingByMongoField() {
        ActionDocument doc = buildDoc("h-1", "Alpha", ActionStatus.ACTIVE, false, 100L);
        PageRequest pageRequest = PageRequest.of(0, 10, Sort.by(Sort.Order.asc(ActionDocument.Fields.actionName)));
        when(actionDocumentRepository.findByActionStatusIn(anyList(), any()))
                .thenReturn(new PageImpl<>(List.of(doc), pageRequest, 1));
        when(actionManagerStatistics.getActionStats("h-1")).thenReturn(buildStats(1, 1, 0, 0));

        Page<ActionOverviewDTO> result = actionManagerService.getActions(List.of(ActionStatus.ACTIVE), pageRequest);

        assertEquals(1, result.getTotalElements());
        assertEquals("Alpha", result.getContent().get(0).getName());
    }
}
