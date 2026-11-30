import React, { useState, useMemo, useEffect, useRef, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  ActionManagerActionItem,
  ActionManagerLifecycleCallbacks,
  ActionManagerRecentJob,
  ActionStatusFilterValue,
  ActionSummaryTemplate,
  ActionSummaryViewMode,
  Badge,
  ConfirmationDialog,
  ColumnMetadata,
  PagingResult,
  GenericActionMetadata,
  SpeedDialActionMetadata,
} from '@hvantran/ui-component-library';
import {
  RefreshCw,
  PlusCircle,
  Eye,
  Trash2,
  Star,
  Download,
} from 'lucide-react';
import { ActionAPI, ActionOverview, JobOverview, ROOT_BREADCRUMB } from '../AppConstants';
import {
  DataTypeDisplayer,
  LocalStorageService,
  RestClient,
} from '../GenericConstants';

const pageIndexStorageKey = 'action-manager-action-table-page-index';
const pageSizeStorageKey = 'action-manager-action-table-size';
const orderByStorageKey = 'action-manager-action-table-order';
const viewModeStorageKey = 'action-manager-view-mode';

function resolveInitialViewMode(): ActionSummaryViewMode {
  const stored = LocalStorageService.getOrDefault(viewModeStorageKey, 'grid');
  if (stored === 'grid' || stored === 'list' || stored === 'workspace') {
    return stored;
  }
  return 'grid';
}

export default function ActionSummary() {
  const navigate = useNavigate();
  const [processTracking, setCircleProcessOpen] = useState(false);
  const initialPagingResult: PagingResult<ActionOverview> = { totalElements: 0, content: [] };
  const [pagingResult, setPagingResult] = useState<PagingResult<ActionOverview>>(initialPagingResult);

  const [viewMode, setViewMode] = useState<ActionSummaryViewMode>(resolveInitialViewMode);
  const [statusFilter, setStatusFilter] = useState<ActionStatusFilterValue>('ALL');
  const [searchText, setSearchText] = useState('');
  const [selectedHash, setSelectedHash] = useState<string | undefined>(undefined);
  const [recentJobs, setRecentJobs] = useState<ActionManagerRecentJob[]>([]);
  const [recentJobsLoading, setRecentJobsLoading] = useState(false);

  const [pageIndex, setPageIndex] = useState(
    parseInt(LocalStorageService.getOrDefault(pageIndexStorageKey, 0), 10)
  );
  const [pageSize, setPageSize] = useState(
    parseInt(LocalStorageService.getOrDefault(pageSizeStorageKey, 12), 10)
  );
  const [orderBy, setOrderBy] = useState(
    LocalStorageService.getOrDefault(orderByStorageKey, 'status')
  );
  const [refreshTrigger, setRefreshTrigger] = useState(0);

  const selectedAction = useRef<{ name: string; hash: string; status: string }>({
    name: '',
    hash: '',
    status: '',
  });
  const [deleteConfirmationDialogOpen, setDeleteConfirmationDialogOpen] = useState(false);

  const restClient = useMemo(() => new RestClient(setCircleProcessOpen), [setCircleProcessOpen]);
  const silentRestClient = useMemo(() => new RestClient(() => {}), []);

  const handleViewModeChange = (mode: ActionSummaryViewMode) => {
    setViewMode(mode);
    LocalStorageService.put(viewModeStorageKey, mode);
  };

  const loadActions = useCallback(() => {
    const queryPageIndex = viewMode === 'workspace' ? 0 : pageIndex;
    const queryPageSize = viewMode === 'workspace' ? 100 : pageSize;
    const statusParam = statusFilter === 'ALL' ? undefined : statusFilter;

    ActionAPI.loadActionSummarysAsync(
      queryPageIndex,
      queryPageSize,
      orderBy,
      restClient,
      (result) => {
        setPagingResult(result);
        if (result.content.length > 0) {
          setSelectedHash((prev) =>
            prev && result.content.some((a) => a.hash === prev) ? prev : result.content[0].hash
          );
        } else {
          setSelectedHash(undefined);
        }
      },
      statusParam
    );
  }, [viewMode, pageIndex, pageSize, orderBy, statusFilter, restClient]);

  useEffect(() => {
    loadActions();
  }, [loadActions, refreshTrigger]);

  useEffect(() => {
    if (viewMode !== 'workspace' || !selectedHash) {
      setRecentJobs([]);
      return;
    }

    let cancelled = false;
    setRecentJobsLoading(true);
    ActionAPI.loadRelatedJobsAsync(
      0,
      5,
      '-startedAt',
      selectedHash,
      silentRestClient,
      (result) => {
        if (!cancelled) {
          const jobs = ((result?.content || []) as JobOverview[]).map((job) => ({
            hash: job.hash,
            name: job.name,
            status: job.status,
            executionStatus: job.executionStatus,
            startedAt: job.startedAt,
            elapsedTime: job.elapsedTime,
            updatedAt: job.updatedAt,
          }));
          setRecentJobs(jobs);
          setRecentJobsLoading(false);
        }
      }
    ).catch(() => {
      if (!cancelled) {
        setRecentJobs([]);
        setRecentJobsLoading(false);
      }
    });

    return () => {
      cancelled = true;
    };
  }, [viewMode, selectedHash, refreshTrigger, silentRestClient]);

  const filteredActions = useMemo(() => {
    const q = searchText.trim().toLowerCase();
    if (!q) return pagingResult.content;
    return pagingResult.content.filter(
      (a) => a.name.toLowerCase().includes(q) || a.hash.toLowerCase().includes(q)
    );
  }, [pagingResult.content, searchText]);

  const statusCounts = useMemo(() => {
    if (statusFilter !== 'ALL') {
      return { [statusFilter]: pagingResult.totalElements };
    }
    const counts: Partial<Record<ActionStatusFilterValue, number>> = {
      ALL: pagingResult.totalElements,
      INITIAL: 0,
      ACTIVE: 0,
      PAUSED: 0,
      ARCHIVED: 0,
      DELETED: 0,
    };
    pagingResult.content.forEach((a) => {
      const key = a.status as ActionStatusFilterValue;
      if (key in counts) {
        counts[key] = (counts[key] || 0) + 1;
      }
    });
    return counts;
  }, [pagingResult, statusFilter]);

  const triggerRefresh = useCallback(() => {
    setRefreshTrigger((prev) => prev + 1);
  }, []);

  const lifecycleCallbacks: ActionManagerLifecycleCallbacks = useMemo(
    () => ({
      onToggleFavorite: (action: ActionManagerActionItem) => {
        ActionAPI.setFavoriteAction(action.hash, !action.isFavorite, restClient, triggerRefresh);
      },
      onPause: (action: ActionManagerActionItem) => {
        ActionAPI.pauseAction(action.hash, restClient, triggerRefresh);
      },
      onRestore: (action: ActionManagerActionItem) => {
        ActionAPI.restoreAction(action.hash, restClient, triggerRefresh);
      },
      onArchive: (action: ActionManagerActionItem) => {
        ActionAPI.archive(action.hash, restClient, triggerRefresh);
      },
      onExport: (action: ActionManagerActionItem) => {
        ActionAPI.export(action.hash, action.name, restClient);
      },
      onDelete: (action: ActionManagerActionItem) => {
        selectedAction.current = {
          name: action.name,
          hash: action.hash,
          status: action.status,
        };
        setDeleteConfirmationDialogOpen(true);
      },
    }),
    [restClient, triggerRefresh]
  );

  const breadcrumbs = [
    { label: ROOT_BREADCRUMB, href: '#' },
    { label: 'Summary' },
  ];

  const columns: ColumnMetadata<ActionOverview>[] = [
    {
      id: 'hash',
      label: 'Hash',
      isHidden: true,
      isKeyColumn: true,
    },
    {
      id: 'name',
      label: 'Name',
      isSortable: true,
      minWidth: 150,
    },
    {
      id: 'status',
      label: 'Status',
      isSortable: true,
      minWidth: 100,
    },
    {
      id: 'numberOfJobs',
      label: 'Total Jobs',
      isSortable: true,
      minWidth: 90,
      align: 'center',
    },
    {
      id: 'numberOfSuccessJobs',
      label: 'Success',
      isSortable: true,
      minWidth: 90,
      align: 'center',
      renderCell: (row) => (
        <Badge variant="success">{row.numberOfSuccessJobs}</Badge>
      ),
    },
    {
      id: 'numberOfFailureJobs',
      label: 'Failed',
      isSortable: true,
      minWidth: 90,
      align: 'center',
      renderCell: (row) => (
        <Badge variant={row.numberOfFailureJobs > 0 ? 'danger' : 'neutral'}>
          {row.numberOfFailureJobs}
        </Badge>
      ),
    },
    {
      id: 'numberOfPendingJobs',
      label: 'Pending',
      isSortable: true,
      minWidth: 90,
      align: 'center',
      renderCell: (row) => (
        <Badge variant="warning">{row.numberOfPendingJobs}</Badge>
      ),
    },
    {
      id: 'createdAt',
      label: 'Created At',
      isSortable: true,
      minWidth: 150,
      format: (val: number) => DataTypeDisplayer.formatDate(val),
    },
    {
      id: 'actions',
      label: '',
      minWidth: 120,
      align: 'right',
      actions: [
        {
          actionIcon: <Star className="w-4 h-4 text-amber-500" />,
          actionLabel: 'Toggle Favorite',
          actionName: 'toggleFavorite',
          onClick: (row: ActionOverview) => () => {
            ActionAPI.setFavoriteAction(row.hash, !row.isFavorite, restClient, triggerRefresh);
          },
        },
        {
          actionIcon: <Download className="w-4 h-4 text-blue-600 dark:text-blue-400" />,
          actionLabel: 'Export Action',
          actionName: 'exportAction',
          onClick: (row: ActionOverview) => () => {
            ActionAPI.export(row.hash, row.name, restClient);
          },
        },
        {
          actionIcon: <Eye className="w-4 h-4 text-secondary-600 dark:text-secondary-300" />,
          actionLabel: 'View details',
          actionName: 'viewDetails',
          onClick: (row: ActionOverview) => () => navigate(`/actions/${row.hash}`),
        },
        {
          actionIcon: <Trash2 className="w-4 h-4 text-error-600" />,
          actionLabel: 'Delete',
          actionName: 'deleteAction',
          onClick: (row: ActionOverview) => () => {
            selectedAction.current = { name: row.name, hash: row.hash, status: row.status };
            setDeleteConfirmationDialogOpen(true);
          },
        },
      ],
    },
  ];

  const headerActions: GenericActionMetadata[] = [
    {
      actionIcon: <RefreshCw className="w-4 h-4" />,
      actionLabel: 'Refresh actions',
      actionName: 'refreshAction',
      onClick: triggerRefresh,
    },
    {
      actionIcon: <PlusCircle className="w-4 h-4" />,
      actionLabel: 'New Action',
      actionName: 'newAction',
      onClick: () => navigate('/actions/new'),
    },
  ];

  const floatingActions: SpeedDialActionMetadata[] = [
    {
      actionIcon: <PlusCircle className="w-5 h-5" />,
      actionLabel: 'New Action',
      actionName: 'newAction',
      onClick: () => navigate('/actions/new'),
    },
  ];

  const isPermanentDelete = selectedAction.current.status === 'DELETED';

  return (
    <>
      <ActionSummaryTemplate<ActionOverview>
        pageTitle="Actions"
        pageSubtitle="Manage action lifecycles, monitor job health, and trigger runs."
        breadcrumbs={breadcrumbs}
        headerActions={headerActions}
        floatingActions={floatingActions}
        viewMode={viewMode}
        onViewModeChange={handleViewModeChange}
        statusFilterBarProps={{
          activeStatus: statusFilter,
          counts: statusCounts,
          onStatusChange: (nextStatus) => {
            setStatusFilter(nextStatus);
            setPageIndex(0);
            LocalStorageService.put(pageIndexStorageKey, 0);
          },
        }}
        workspaceProps={{
          actions: filteredActions,
          selectedHash,
          onSelectAction: (action) => setSelectedHash(action.hash),
          onOpenDetail: (action) => navigate(`/actions/${action.hash}`),
          callbacks: lifecycleCallbacks,
          recentJobs,
          recentJobsLoading,
          onJobClick: (job, action) => navigate(`/actions/${action.hash}/jobs/${job.hash}`),
          loading: processTracking,
          searchText,
          onSearchChange: setSearchText,
        }}
        gridProps={{
          actions: filteredActions,
          loading: processTracking,
          onActionClick: (action) => navigate(`/actions/${action.hash}`),
          callbacks: lifecycleCallbacks,
          searchText,
          onSearchChange: setSearchText,
          totalCount: statusFilter === 'ALL' ? filteredActions.length : pagingResult.totalElements,
          pageIndex,
          pageSize,
          onPageChange: (nextIndex) => {
            setPageIndex(nextIndex);
            LocalStorageService.put(pageIndexStorageKey, nextIndex);
          },
        }}
        tableProps={{
          name: 'Action Overview',
          columns,
          keyColumn: 'hash',
          loading: processTracking,
          pagingResult,
          pagingOptions: {
            pageIndex,
            pageSize,
            orderBy,
            searchText,
            rowsPerPageOptions: [10, 20, 50, 100],
            onPageChange: (pIndex, pSize, pOrderBy) => {
              setPageIndex(pIndex);
              setPageSize(pSize);
              setOrderBy(pOrderBy);
              LocalStorageService.put(pageIndexStorageKey, pIndex);
              LocalStorageService.put(pageSizeStorageKey, pSize);
              LocalStorageService.put(orderByStorageKey, pOrderBy);
            },
          },
          onRowClickCallback: (row: ActionOverview) => navigate(`/actions/${row.hash}`),
        }}
      />

      <ConfirmationDialog
        open={deleteConfirmationDialogOpen}
        title={isPermanentDelete ? 'Permanently Delete Action' : 'Delete Action'}
        content={
          isPermanentDelete
            ? `Are you sure you want to permanently delete "${selectedAction.current.name}"? This cannot be undone.`
            : `Are you sure you want to move "${selectedAction.current.name}" to Deleted?`
        }
        positiveText={isPermanentDelete ? 'Permanently Delete' : 'Yes, Delete'}
        negativeText="Cancel"
        negativeAction={() => setDeleteConfirmationDialogOpen(false)}
        positiveAction={() => {
          const deleteFn = isPermanentDelete
            ? ActionAPI.permanentDeleteAction
            : ActionAPI.softDeleteAction;
          deleteFn(selectedAction.current.hash, restClient, triggerRefresh);
          setDeleteConfirmationDialogOpen(false);
        }}
      />
    </>
  );
}
