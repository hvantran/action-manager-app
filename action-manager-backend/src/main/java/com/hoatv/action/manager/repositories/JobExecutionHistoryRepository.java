package com.hoatv.action.manager.repositories;

import com.hoatv.action.manager.collections.JobExecutionHistoryDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JobExecutionHistoryRepository extends MongoRepository<JobExecutionHistoryDocument, String> {

    Page<JobExecutionHistoryDocument> findByJobId(String jobId, Pageable pageable);

    void deleteByJobId(String jobId);

    void deleteByActionId(String actionId);
}
