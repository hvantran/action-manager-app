package com.hoatv.action.manager.repositories;

import com.hoatv.action.manager.collections.ActionDocument;
import com.hoatv.action.manager.collections.ActionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;

public interface ActionDocumentRepositoryCustom {

    Page<ActionDocument> findByActionStatusInSorted(Collection<ActionStatus> actionStatuses, Pageable pageable);

    Page<ActionDocument> searchByNameOrDescriptionSorted(String searchText, Pageable pageable);
}
