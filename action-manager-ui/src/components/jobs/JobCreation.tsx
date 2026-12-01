import React, { useState, useMemo, useEffect } from 'react';
import { useNavigate, useParams, useLocation } from 'react-router-dom';
import {
  JobCreationTemplate,
  ActionManagerDryRunResultModal,
  StepMetadata,
  PropertyMetadata,
  PropType,
  Button,
  Card,
} from '@hvantran/ui-component-library';
import { Wrench } from 'lucide-react';
import {
  DEFAULT_JOB_CONTENT,
  DryRunResult,
  JOB_CATEGORY_VALUES,
  JOB_OUTPUT_TARGET_VALUES,
  JOB_SCHEDULE_TIME_SELECTION,
  JOB_STATUS_SELECTION,
  JobAPI,
  JobDetailMetadata,
  ROOT_BREADCRUMB,
} from '../AppConstants';
import { RestClient } from '../GenericConstants';

export default function JobCreation() {
  const navigate = useNavigate();
  const targetAction = useParams();
  const location = useLocation();
  const actionId = targetAction.actionId;
  const copyJobId = location.state?.copyJobId || '';

  if (!actionId) {
    throw new Error('Action is required');
  }

  const [activeStep, setActiveStep] = useState(0);
  const [processTracking, setCircleProcessOpen] = useState(false);
  const [dryRunModalOpen, setDryRunModalOpen] = useState(false);
  const [dryRunLoading, setDryRunLoading] = useState(false);
  const [dryRunResult, setDryRunResult] = useState<DryRunResult | null>(null);
  const [dryRunError, setDryRunError] = useState<string | null>(null);
  const [cronPreview, setCronPreview] = useState<Array<string>>([]);
  const [cronPreviewError, setCronPreviewError] = useState<string | null>(null);
  const restClient = useMemo(() => new RestClient(setCircleProcessOpen), [setCircleProcessOpen]);

  const [steps, setSteps] = useState<StepMetadata[]>([
    {
      name: 'jobDefinition',
      label: 'Job Information',
      description: 'Define job configurations, execution schedule and script content',
      properties: [
        {
          propName: 'name',
          propLabel: 'Name',
          propValue: '',
          isRequired: true,
          colSpan: 6,
          propType: PropType.InputText,
        },
        {
          propName: 'status',
          propLabel: 'Status',
          propValue: 'INITIAL',
          isRequired: true,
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
          colSpan: 6,
          propType: PropType.Switcher,
        },
        {
          propName: 'category',
          propLabel: 'Category',
          propValue: 'IO',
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
          colSpan: 6,
          propType: PropType.Switcher,
        },
        {
          propName: 'scheduleInterval',
          propLabel: 'Schedule Period',
          propValue: 0,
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
          propDescription: '6 fields: second minute hour day-of-month month day-of-week. Example: 0 */5 * * * *',
          propValue: '',
          colSpan: 6,
          propType: PropType.InputText,
          dependOn: [{ propName: 'scheduleMode', equals: 'CRON' }],
        },
        {
          propName: 'timezone',
          propLabel: 'Timezone',
          propDescription: 'IANA timezone. Example: Asia/Ho_Chi_Minh or UTC',
          propValue: 'UTC',
          colSpan: 6,
          propType: PropType.InputText,
          dependOn: [{ propName: 'scheduleMode', equals: 'CRON' }],
        },
        {
          propName: 'outputTargets',
          propLabel: 'Output Target',
          propValue: ['CONSOLE'],
          colSpan: 12,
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
          colSpan: 12,
          propType: PropType.CodeEditor,
          codeEditorMeta: {
            height: '150px',
            codeLanguages: ['json'],
          },
        },
        {
          propName: 'content',
          propLabel: 'Job Script (JavaScript)',
          isRequired: true,
          propValue: DEFAULT_JOB_CONTENT,
          colSpan: 12,
          propType: PropType.CodeEditor,
          codeEditorMeta: {
            height: '350px',
            codeLanguages: ['javascript'],
          },
        },
      ],
    },
  ]);

  useEffect(() => {
    if (copyJobId) {
      JobAPI.load(copyJobId, restClient, (jobDetail: JobDetailMetadata) => {
        setSteps((prevSteps) => [
          {
            ...prevSteps[0],
            properties: prevSteps[0].properties.map((p) => {
              if (p.propName === 'name') {
                return { ...p, propValue: `${jobDetail.name || ''} - Copy` };
              }
              if (p.propName === 'scheduleMode') {
                return { ...p, propValue: jobDetail.cronExpression ? 'CRON' : 'INTERVAL' };
              }
              const val = (jobDetail as any)[p.propName];
              return val !== undefined ? { ...p, propValue: val } : p;
            }),
          },
        ]);
      });
    }
  }, [copyJobId, restClient]);

  useEffect(() => {
    const scheduledMode = steps[0].properties.find((p) => p.propName === 'scheduleMode')?.propValue;
    const expression = steps[0].properties.find((p) => p.propName === 'cronExpression')?.propValue;
    const timezone = steps[0].properties.find((p) => p.propName === 'timezone')?.propValue || 'UTC';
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
  }, [steps, restClient]);

  const handlePropertyChange = (stepIndex: number, propName: string, value: any) => {
    setSteps((prev) =>
      prev.map((step, idx) => {
        if (idx !== stepIndex) return step;
        return {
          ...step,
          properties: step.properties.map((p) => {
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
          }),
        };
      })
    );
  };

  const handleFinish = (finalSteps: StepMetadata[]) => {
    const props = finalSteps[0].properties;
    JobAPI.create(actionId, restClient, props as any, () => {
      navigate(`/actions/${actionId}`);
    });
  };

  const breadcrumbs = [
    { label: ROOT_BREADCRUMB, href: '/actions' },
    { label: actionId, href: `/actions/${actionId}` },
    { label: 'New Job' },
  ];

  const handleDryRun = () => {
    const props = steps[0].properties;
    setDryRunResult(null);
    setDryRunError(null);
    setDryRunLoading(true);
    setDryRunModalOpen(true);
    JobAPI.dryRun(
      restClient,
      props as any,
      actionId,
      (result) => setDryRunResult(result),
      (errorMessage) => setDryRunError(errorMessage)
    ).finally(() => setDryRunLoading(false));
  };

  return (
    <>
      <JobCreationTemplate
        pageTitle="Create New Job"
        breadcrumbs={breadcrumbs}
        steps={steps}
        activeStep={activeStep}
        onStepChange={setActiveStep}
        onPropertyChange={handlePropertyChange}
        onFinish={handleFinish}
        onCancel={() => navigate(`/actions/${actionId}`)}
        loading={processTracking}
      />

      <div className="w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 pb-6 flex justify-end">
        <Button
          variant="outlined"
          onClick={handleDryRun}
          disabled={dryRunLoading}
          className="inline-flex items-center gap-2"
        >
          <Wrench className="w-4 h-4" />
          <span>Dry Run</span>
        </Button>
      </div>

      <ActionManagerDryRunResultModal
        isOpen={dryRunModalOpen}
        onClose={() => setDryRunModalOpen(false)}
        loading={dryRunLoading}
        result={dryRunResult}
        requestError={dryRunError}
      />
      {(cronPreview.length > 0 || cronPreviewError) && (
        <div className="w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 pb-6">
          <Card variant="outlined" className="p-4">
            <strong>Next executions</strong>
            {cronPreviewError ? (
              <>{cronPreviewError}</>
            ) : (
              cronPreview.map((timestamp) => (
                <React.Fragment key={timestamp}>{timestamp}</React.Fragment>
              ))
            )}
          </Card>
        </div>
      )}
    </>
  );
}
