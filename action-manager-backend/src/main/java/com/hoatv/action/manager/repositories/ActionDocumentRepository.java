package com.hoatv.action.manager.repositories;

import com.hoatv.action.manager.collections.ActionDocument;
import com.hoatv.action.manager.collections.ActionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Set;

@Repository
public interface ActionDocumentRepository extends MongoRepository<ActionDocument, String> {

    @Query("{actionName: {$regex : ?0, $options: 'i'}}")
    List<ActionDocument> findActionByName(String actionName);

    @Query("{actionName: {$regex : ?0, $options: 'i'}}")
    Page<ActionDocument> findActionByName(String actionName, Pageable pageable);

    /**
     * Search actions by name OR description (case-insensitive)
     * Uses MongoDB $or operator with regex matching
     * 
     * @param searchText the text to search for in name or description
     * @param pageable pagination information
     * @return page of matching action documents
     */
    @Query("{ $or: [ " +
           "  { 'actionName': { $regex: ?0, $options: 'i' } }, " +
           "  { 'actionDescription': { $regex: ?0, $options: 'i' } } " +
           "] }")
    Page<ActionDocument> searchByNameOrDescription(String searchText, Pageable pageable);

    @Query("{ $or: [ " +
           "  { 'actionName': { $regex: ?0, $options: 'i' } }, " +
           "  { 'actionDescription': { $regex: ?0, $options: 'i' } } " +
           "] }")
    List<ActionDocument> searchByNameOrDescription(String searchText);

    List<ActionDocument> findByHashIn(Set<String> actionIds);

    List<ActionDocument> findByActionStatus(ActionStatus actionStatus);
    List<ActionDocument> findByActionStatusIn(Collection<ActionStatus> actionStatuses);
    Page<ActionDocument> findByActionStatusIn(Collection<ActionStatus> actionStatuses, Pageable pageable);
}
