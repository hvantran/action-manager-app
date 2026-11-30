package com.hoatv.action.manager.repositories;

import com.hoatv.action.manager.collections.ActionDocument;
import com.hoatv.action.manager.collections.ActionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.AddFieldsOperation;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.ComparisonOperators;
import org.springframework.data.mongodb.core.aggregation.ConditionalOperators;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Repository
public class ActionDocumentRepositoryImpl implements ActionDocumentRepositoryCustom {

    private static final String STATUS_PRIORITY_FIELD = "statusPriority";

    private final MongoTemplate mongoTemplate;

    public ActionDocumentRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public Page<ActionDocument> findByActionStatusInSorted(Collection<ActionStatus> actionStatuses, Pageable pageable) {
        Criteria criteria = Criteria.where(ActionDocument.Fields.actionStatus).in(actionStatuses);
        return findSortedPage(criteria, pageable);
    }

    @Override
    public Page<ActionDocument> searchByNameOrDescriptionSorted(String searchText, Pageable pageable) {
        Criteria criteria = new Criteria().orOperator(
                Criteria.where(ActionDocument.Fields.actionName).regex(searchText, "i"),
                Criteria.where(ActionDocument.Fields.actionDescription).regex(searchText, "i")
        );
        return findSortedPage(criteria, pageable);
    }

    private Page<ActionDocument> findSortedPage(Criteria criteria, Pageable pageable) {
        boolean sortByStatus = pageable.getSort().stream()
                .anyMatch(order -> ActionDocument.Fields.actionStatus.equals(order.getProperty()));

        List<ActionDocument> documents = sortByStatus
                ? findWithStatusPriorityAggregation(criteria, pageable)
                : mongoTemplate.find(Query.query(criteria).with(pageable), ActionDocument.class);

        return PageableExecutionUtils.getPage(
                documents,
                pageable,
                () -> mongoTemplate.count(Query.query(criteria), ActionDocument.class)
        );
    }

    private List<ActionDocument> findWithStatusPriorityAggregation(Criteria criteria, Pageable pageable) {
        List<AggregationOperation> operations = new ArrayList<>();
        operations.add(Aggregation.match(criteria));
        operations.add(buildStatusPriorityStage());
        operations.add(Aggregation.sort(mapStatusSort(pageable.getSort())));
        if (pageable.isPaged()) {
            operations.add(Aggregation.skip(pageable.getOffset()));
            operations.add(Aggregation.limit(pageable.getPageSize()));
        }
        return mongoTemplate.aggregate(
                Aggregation.newAggregation(operations),
                ActionDocument.class,
                ActionDocument.class
        ).getMappedResults();
    }

    private static AddFieldsOperation buildStatusPriorityStage() {
        ConditionalOperators.Switch statusSwitch = ConditionalOperators.Switch.switchCases(
                ConditionalOperators.Switch.CaseOperator.when(
                        ComparisonOperators.Eq.valueOf(ActionDocument.Fields.actionStatus).equalToValue(ActionStatus.ACTIVE.name())
                ).then(0),
                ConditionalOperators.Switch.CaseOperator.when(
                        ComparisonOperators.Eq.valueOf(ActionDocument.Fields.actionStatus).equalToValue(ActionStatus.PAUSED.name())
                ).then(1),
                ConditionalOperators.Switch.CaseOperator.when(
                        ComparisonOperators.Eq.valueOf(ActionDocument.Fields.actionStatus).equalToValue(ActionStatus.ARCHIVED.name())
                ).then(2),
                ConditionalOperators.Switch.CaseOperator.when(
                        ComparisonOperators.Eq.valueOf(ActionDocument.Fields.actionStatus).equalToValue(ActionStatus.INITIAL.name())
                ).then(3),
                ConditionalOperators.Switch.CaseOperator.when(
                        ComparisonOperators.Eq.valueOf(ActionDocument.Fields.actionStatus).equalToValue(ActionStatus.DELETED.name())
                ).then(4)
        ).defaultTo(5);

        return Aggregation.addFields()
                .addField(STATUS_PRIORITY_FIELD)
                .withValue(statusSwitch)
                .build();
    }

    private static Sort mapStatusSort(Sort sort) {
        List<Sort.Order> mappedOrders = sort.stream()
                .map(order -> ActionDocument.Fields.actionStatus.equals(order.getProperty())
                        ? new Sort.Order(order.getDirection(), STATUS_PRIORITY_FIELD)
                        : order)
                .toList();
        return Sort.by(mappedOrders);
    }
}
