package com.hoatv.action.manager.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.hoatv.action.manager.api.ActionManagerService;
import com.hoatv.action.manager.api.JobManagerService;
import com.hoatv.action.manager.collections.JobDocument;
import com.hoatv.action.manager.repositories.ActionDocumentRepository;
import com.hoatv.action.manager.repositories.JobDocumentRepository;
import com.hoatv.action.manager.repositories.JobExecutionResultDocumentRepository;
import com.hoatv.action.manager.services.JobManagerStatistics;

@WebMvcTest(ActionControllerV1.class)
@ContextConfiguration(classes = SecurityTestConfig.class)
@DisplayName("Action Jobs API Sorting & Pagination Tests")
class ActionControllerJobsTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MongoDatabaseFactory mongoDatabaseFactory;

    @MockBean
    private ActionManagerService actionManagerService;

    @MockBean
    private JobManagerService jobManagerService;

    @MockBean
    private ActionDocumentRepository actionDocumentRepository;

    @MockBean
    private JobDocumentRepository jobDocumentRepository;

    @MockBean
    private JobExecutionResultDocumentRepository jobExecutionResultDocumentRepository;

    @MockBean
    private JobManagerStatistics jobManagerStatistics;

    @Test
    @WithMockUser(username = "testuser", roles = "ACTION_VIEWER")
    void should_sortAscendingByJobName_when_orderByName() throws Exception {
        when(jobManagerService.getJobsFromAction(eq("act-1"), any(PageRequest.class), isNull()))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/v1/actions/act-1/jobs")
                .param("pageIndex", "1")
                .param("pageSize", "20")
                .param("orderBy", "name"))
                .andExpect(status().isOk());

        PageRequest expected = PageRequest.of(1, 20, Sort.by(Sort.Order.asc(JobDocument.Fields.jobName)));
        verify(jobManagerService).getJobsFromAction("act-1", expected, null);
    }

    @Test
    @WithMockUser(username = "testuser", roles = "ACTION_VIEWER")
    void should_sortDescendingByUpdatedAt_when_orderByNegativeUpdatedAt() throws Exception {
        when(jobManagerService.getJobsFromAction(eq("act-1"), any(PageRequest.class), isNull()))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/v1/actions/act-1/jobs")
                .param("pageIndex", "0")
                .param("pageSize", "10")
                .param("orderBy", "-updatedAt"))
                .andExpect(status().isOk());

        PageRequest expected = PageRequest.of(0, 10, Sort.by(Sort.Order.desc(JobDocument.Fields.updatedAt)));
        verify(jobManagerService).getJobsFromAction("act-1", expected, null);
    }

    @Test
    @WithMockUser(username = "testuser", roles = "ACTION_VIEWER")
    void should_fallbackToCreatedAtDesc_when_orderByUnknownOrMissing() throws Exception {
        when(jobManagerService.getJobsFromAction(eq("act-1"), any(PageRequest.class), isNull()))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/v1/actions/act-1/jobs")
                .param("pageIndex", "0")
                .param("pageSize", "10")
                .param("orderBy", "unknownField"))
                .andExpect(status().isOk());

        PageRequest expected = PageRequest.of(0, 10, Sort.by(Sort.Order.desc(JobDocument.Fields.createdAt)));
        verify(jobManagerService).getJobsFromAction("act-1", expected, null);
    }
}
