import React, { useState, useMemo, useEffect, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  PageHeader,
  Tabs,
  Card,
  DynamicForm,
  ConfirmationDialog,
  ActionManagerDryRunResultModal,
  PropertyMetadata,
  PropType,
  GenericActionMetadata,
  TabItem,
} from '@hvantran/ui-component-library';
import {
  Edit2,
  Save,
  Trash2,
  RefreshCw,
  Play,
  Pause,
  RotateCcw,
  Wrench,
  Settings,
  Clock,
} from 'lucide-react';
import {
  JobAPI,
  ActionAPI,
  DryRunResult,
  JobDetailMetadata,
  TemplateAPI,
  TemplateOverview,
  JOB_CATEGORY_VALUES,
  JOB_OUTPUT_TARGET_VALUES,
  JOB_SCHEDULE_TIME_SELECTION,
  JOB_STATUS_SELECTION,
  ROOT_BREADCRUMB,
} from '../AppConstants';
import { RestClient } from '../GenericConstants';
import JobExecutionHistory from './JobExecutionHistory';

export default function JobDetail() {
  const navigate = useNavigate();
  const targetJob = useParams();
  const jobId = targetJob.jobId;
  const actionId = targetJob.actionId || '';

  if (!jobId) {
    throw new Error('JobId is required');
  }

  const jobName = useRef('');
  const [isEditing, setIsEditing] = useState(false);
  const [isPausedJob, setIsPausedJob] = useState(false);
  const [activeTab, setActiveTab] = useState('configurations');
  const [processTracking, setCircleProcessOpen] = useState(false);
  const [executionRefreshKey, setExecutionRefreshKey] = useState(0);
  const [deleteConfirmationDialogOpen, setDeleteConfirmationDialogOpen] = useState(false);
  const [dryRunModalOpen, setDryRunModalOpen] = useState(false);
  const [dryRunLoading, setDryRunLoading] = useState(false);
  const [dryRunResult, setDryRunResult] = useState<DryRunResult | null>(null);
  const [dryRunError, setDryRunError] = useState<string | null>(null);
  const [cronPreview, setCronPreview] = useState<Array<string>>([]);
  const [cronPreviewError, setCronPreviewError] = useState<string | null>(null);

  const restClient = useMemo(() => new RestClient(setCircleProcessOpen), [setCircleProcessOpen]);
  const executionRestClient = useMemo(() => new RestClient(() => {}), []);

  const [properties, setProperties] = useState<PropertyMetadata[]>([
    {
      propName: 'name',
      propLabel: 'Name',
      propValue: '',
      isRequired: true,
      disabled: true,
      colSpan: 6,
      propType: PropType.InputText,
    },
    {
      propName: 'status',
      propLabel: 'Status',
      propValue: 'INITIAL',
      disabled: true,
      colSpan: 6,
      propType: PropType.Selection,
      selectionMeta: {
        selections: JOB_STATUS_SELECTION,
      },
    },
    {
      propName: 'isAsync',
      propLabel: 'Asynchronous Execution',
      propValue: false,
      disabled: true,
      colSpan: 6,
      propType: PropType.Switcher,
    },
    {
      propName: 'category',
      propLabel: 'Category',
      propValue: 'IO',
      disabled: true,
      colSpan: 6,
      propType: PropType.Selection,
      selectionMeta: {
        selections: JOB_CATEGORY_VALUES,
      },
    },
    {
      propName: 'isScheduled',
      propLabel: 'Scheduled Job',
      propValue: false,
      disabled: true,
      colSpan: 6,
      propType: PropType.Switcher,
    },
    {
      propName: 'scheduleInterval',
      propLabel: 'Schedule Period',
      propValue: 0,
      disabled: true,
      colSpan: 6,
      propType: PropType.Selection,
      dependOn: [{ propName: 'scheduleMode', equals: 'INTERVAL' }],
      selectionMeta: {
        selections: JOB_SCHEDULE_TIME_SELECTION,
      },
    },
    {
      propName: 'scheduleMode',
      propLabel: 'Schedule Type',
      propValue: 'INTERVAL',
      disabled: true,
      colSpan: 6,
      propType: PropType.Selection,
      dependOn: [{ propName: 'isScheduled', equals: true }],
      selectionMeta: {
        selections: [
          { label: 'Interval', value: 'INTERVAL' },
          { label: 'Cron', value: 'CRON' },
        ],
      },
    },
    {
      propName: 'cronExpression',
      propLabel: 'Cron Expression',
      propValue: '',
      disabled: true,
      colSpan: 6,
      propType: PropType.InputText,
      dependOn: [{ propName: 'scheduleMode', equals: 'CRON' }],
    },
    {
      propName: 'timezone',
      propLabel: 'Timezone',
      propValue: 'UTC',
      disabled: true,
      colSpan: 6,
      propType: PropType.InputText,
      dependOn: [{ propName: 'scheduleMode', equals: 'CRON' }],
    },
    {
      propName: 'outputTargets',
      propLabel: 'Output Target',
      propValue: ['CONSOLE'],
      disabled: true,
      colSpan: 6,
      propType: PropType.Selection,
      selectionMeta: {
        selections: JOB_OUTPUT_TARGET_VALUES,
        isMultiple: true,
      },
    },
    {
      propName: 'description',
      propLabel: 'Description',
      propValue: '',
      disabled: true,
      colSpan: 12,
      propType: PropType.Textarea,
      textareaFieldMeta: {
        rows: 3,
        placeholder: 'Job description...',
      },
    },
    {
      propName: 'configurations',
      propLabel: 'Configurations (JSON)',
      isRequired: true,
      propValue: '{}',
      disabled: true,
      colSpan: 12,
      propType: PropType.CodeEditor,
      codeEditorMeta: {
        height: '150px',
        codeLanguages: ['json'],
      },
    },
    {
      propName: 'content',
      propLabel: 'Content Script (JavaScript)',
      isRequired: true,
      propValue: '',
      disabled: true,
      colSpan: 12,
      propType: PropType.CodeEditor,
      codeEditorMeta: {
        height: '400px',
        codeLanguages: ['javascript'],
      },
    },
  ]);

  const loadJob = () => {
    JobAPI.load(jobId, restClient, (jobDetail: JobDetailMetadata) => {
      jobName.current = jobDetail.name || '';
      setIsPausedJob(jobDetail.status === 'PAUSED');

      setProperties((prev) =>
        prev.map((p) => {
          if (p.propName === 'scheduleMode') {
            return { ...p, propValue: jobDetail.cronExpression ? 'CRON' : 'INTERVAL' };
          }
          const val = (jobDetail as any)[p.propName];
          return val !== undefined ? { ...p, propValue: val } : p;
        })
      );
    });
  };

  useEffect(() => {
    loadJob();
  }, [jobId]);

  useEffect(() => {
    const scheduledMode = properties.find((p) => p.propName === 'scheduleMode')?.propValue;
    const expression = properties.find((p) => p.propName === 'cronExpression')?.propValue;
    const timezone = properties.find((p) => p.propName === 'timezone')?.propValue || 'UTC';
    if (scheduledMode !== 'CRON' || !expression) {
      setCronPreview([]);
      setCronPreviewError(null);
      return;
    }
    const timeout = window.setTimeout(() => {
      JobAPI.previewCron(expression, timezone, restClient)
        .then((preview) => {
          setCronPreview(preview.nextExecutions);
          setCronPreviewError(null);
        })
        .catch((error) => {
          setCronPreview([]);
          setCronPreviewError(error instanceof Error ? error.message : 'Invalid cron expression');
        });
    }, 300);
    return () => window.clearTimeout(timeout);
  }, [properties, restClient]);

  const handlePropertyChange = (propName: string, value: any) => {
    setProperties((prev) =>
      prev.map((p) => {
        if (p.propName === propName) {
          return { ...p, propValue: value };
        }
        if (propName === 'scheduleMode' && value === 'CRON' && p.propName === 'scheduleInterval') {
          return { ...p, propValue: 0 };
        }
        if (propName === 'scheduleMode' && value === 'INTERVAL'
            && (p.propName === 'cronExpression' || p.propName === 'timezone')) {
          return { ...p, propValue: p.propName === 'timezone' ? 'UTC' : '' };
        }
        return p;
      })
    );
  };

  const handleToggleEdit = () => {
    const nextEditing = !isEditing;
    setIsEditing(nextEditing);
    setProperties((prev) =>
      prev.map((p) => {
        if (p.propName === 'name') return p; // Name is read-only
        return { ...p, disabled: !nextEditing };
      })
    );
  };

  const handleSave = () => {
    JobAPI.update(jobId, restClient, properties as any, () => {
      handleToggleEdit();
      loadJob();
    });
  };

  const handlePauseResume = () => {
    if (isPausedJob) {
      setIsPausedJob(false);
      JobAPI.resume(actionId, jobId, jobName.current, restClient);
    } else {
      setIsPausedJob(true);
      JobAPI.pause(jobId, jobName.current, restClient);
    }
  };

  const breadcrumbs = [
    { label: ROOT_BREADCRUMB, href: '/actions' },
    { label: actionId || 'Action', href: `/actions/${actionId}` },
    { label: 'Jobs', href: '/jobs' },
    { label: jobName.current || jobId },
  ];

  const headerActions: GenericActionMetadata[] = [
    {
      actionName: 'refresh',
      actionLabel: 'Refresh',
      actionIcon: <RefreshCw className="w-4 h-4" />,
      onClick: () => {
        loadJob();
        setExecutionRefreshKey((prev) => prev + 1);
      },
    },
    {
      actionName: 'toggleEdit',
      actionLabel: isEditing ? 'Cancel Edit' : 'Edit',
      actionIcon: <Edit2 className="w-4 h-4" />,
      onClick: handleToggleEdit,
    },
  ];

  if (isEditing) {
    headerActions.push({
      actionName: 'save',
      actionLabel: 'Save Changes',
      actionIcon: <Save className="w-4 h-4 text-primary-600" />,
      onClick: handleSave,
    });
  }

  headerActions.push(
    {
      actionName: 'pauseResume',
      actionLabel: isPausedJob ? 'Resume Job' : 'Pause Job',
      actionIcon: isPausedJob ? (
        <Play className="w-4 h-4 text-success-600" />
      ) : (
        <Pause className="w-4 h-4 text-warning-600" />
      ),
      onClick: handlePauseResume,
    },
    {
      actionName: 'replay',
      actionLabel: 'Replay Job',
      actionIcon: <RotateCcw className="w-4 h-4" />,
      onClick: () => {
        ActionAPI.replayJob(actionId, jobId, restClient).then(() => {
          setExecutionRefreshKey((prev) => prev + 1);
        });
      },
    },
    {
      actionName: 'dryRun',
      actionLabel: 'Dry Run',
      actionIcon: <Wrench className="w-4 h-4" />,
      onClick: () => {
        setDryRunResult(null);
        setDryRunError(null);
        setDryRunLoading(true);
        setDryRunModalOpen(true);
        JobAPI.dryRun(
          restClient,
          properties as any,
          actionId,
          (result) => setDryRunResult(result),
          (errorMessage) => setDryRunError(errorMessage)
        ).finally(() => setDryRunLoading(false));
      },
    },
    {
      actionName: 'delete',
      actionLabel: 'Delete Job',
      actionIcon: <Trash2 className="w-4 h-4 text-error-600" />,
      onClick: () => setDeleteConfirmationDialogOpen(true),
    }
  );

  const tabs: TabItem[] = [
    {
      id: 'configurations',
      label: 'Configurations',
      icon: <Settings className="w-4 h-4" />,
    },
    {
      id: 'execution-history',
      label: 'Execution History',
      icon: <Clock className="w-4 h-4" />,
    },
  ];

  return (
    <div
      role="main"
      className="w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 py-6 font-sans"
    >
      <PageHeader
        title={`Job: ${jobName.current || jobId}`}
        breadcrumbs={breadcrumbs}
        actions={headerActions}
      />

      <Tabs
        tabs={tabs}
        activeTab={activeTab}
        onChange={setActiveTab}
        className="mb-6"
      />

      {activeTab === 'configurations' ? (
        <>
          <Card variant="outlined" className="p-6">
            <DynamicForm
              properties={properties}
              onChange={handlePropertyChange}
              disabled={!isEditing}
            />
          </Card>
          {(cronPreview.length > 0 || cronPreviewError) && (
            <Card variant="outlined" className="p-4 mt-4">
              <strong>Next executions</strong>
              {cronPreviewError ? (
                <>{cronPreviewError}</>
              ) : (
                cronPreview.map((timestamp) => (
                  <React.Fragment key={timestamp}>{timestamp}</React.Fragment>
                ))
              )}
            </Card>
          )}
        </>
      ) : (
        <JobExecutionHistory
          jobId={jobId}
          restClient={executionRestClient}
          refreshTrigger={executionRefreshKey}
          embedded={true}
        />
      )}

      <ConfirmationDialog
        open={deleteConfirmationDialogOpen}
        title="Delete Job"
        content={
          <p>
            Are you sure you want to delete <b>{jobName.current}</b> job? This action cannot be undone.
          </p>
        }
        positiveText="Yes, Delete"
        negativeText="Cancel"
        negativeAction={() => setDeleteConfirmationDialogOpen(false)}
        positiveAction={() => {
          JobAPI.delete(jobId, jobName.current, restClient, () => {
            navigate(actionId ? `/actions/${actionId}` : '/jobs');
          });
          setDeleteConfirmationDialogOpen(false);
        }}
      />

      <ActionManagerDryRunResultModal
        isOpen={dryRunModalOpen}
        onClose={() => setDryRunModalOpen(false)}
        loading={dryRunLoading}
        result={dryRunResult}
        requestError={dryRunError}
      />
    </div>
  );
}
