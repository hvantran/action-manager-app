import React, { useState, useEffect, useCallback } from 'react';
import {
  DataTable,
  JobStatusBadge,
  TextTruncate,
  Modal,
  Button,
  ColumnMetadata,
  PagingResult,
} from '@hvantran/ui-component-library';
import {
  Clock,
  Terminal,
  AlertTriangle,
  ChevronDown,
  ChevronRight,
  Copy,
  Check,
  RefreshCw,
} from 'lucide-react';
import { JobAPI, JobExecutionHistory as JobExecutionHistoryItem } from '../AppConstants';
import { DataTypeDisplayer, RestClient } from '../GenericConstants';

export interface JobExecutionHistoryProps {
  jobId: string;
  restClient: RestClient;
  refreshTrigger?: number;
  initialExecutions?: PagingResult;
  embedded?: boolean;
}

export const JobExecutionHistory: React.FC<JobExecutionHistoryProps> = ({
  jobId,
  restClient,
  refreshTrigger = 0,
  initialExecutions,
  embedded = false,
}) => {
  const [pageIndex, setPageIndex] = useState(0);
  const [pageSize, setPageSize] = useState(10);
  const [loading, setLoading] = useState(false);
  const [pagingResult, setPagingResult] = useState<PagingResult>(
    initialExecutions || { totalElements: 0, content: [] }
  );
  const [selectedRun, setSelectedRun] = useState<JobExecutionHistoryItem | null>(null);
  const [outputExpanded, setOutputExpanded] = useState(true);
  const [errorExpanded, setErrorExpanded] = useState(true);
  const [copiedSection, setCopiedSection] = useState<'output' | 'error' | null>(null);

  const loadExecutions = useCallback(() => {
    if (initialExecutions && refreshTrigger === 0) {
      return;
    }
    setLoading(true);
    JobAPI.loadExecutionsAsync(jobId, pageIndex, pageSize, restClient, (data: PagingResult) => {
      setPagingResult(data);
    }).finally(() => {
      setLoading(false);
    });
  }, [jobId, pageIndex, pageSize, restClient, refreshTrigger, initialExecutions]);

  useEffect(() => {
    loadExecutions();
  }, [loadExecutions]);

  const handleOpenViewer = (run: JobExecutionHistoryItem) => {
    setSelectedRun(run);
    setOutputExpanded(Boolean(run.output));
    setErrorExpanded(Boolean(run.failureNotes));
    setCopiedSection(null);
  };

  const handleCopy = (text: string, section: 'output' | 'error') => {
    if (navigator?.clipboard?.writeText) {
      navigator.clipboard.writeText(text);
    }
    setCopiedSection(section);
    setTimeout(() => setCopiedSection(null), 2000);
  };

  const columns: ColumnMetadata<JobExecutionHistoryItem>[] = [
    {
      id: 'hash',
      label: 'Run ID',
      isHidden: true,
      isKeyColumn: true,
    },
    {
      id: 'executionStatus',
      label: 'Status',
      minWidth: 130,
      renderCell: (row: JobExecutionHistoryItem) => (
        <JobStatusBadge status={(row.executionStatus || 'PENDING') as any} />
      ),
    },
    {
      id: 'startedAt',
      label: 'Started At',
      minWidth: 160,
      format: (val: number) => DataTypeDisplayer.formatDate(val),
    },
    {
      id: 'endedAt',
      label: 'Ended At',
      minWidth: 160,
      format: (val: number) => DataTypeDisplayer.formatDate(val),
    },
    {
      id: 'elapsedTime',
      label: 'Duration',
      minWidth: 120,
      renderCell: (row: JobExecutionHistoryItem) => (
        <span className="text-xs font-mono text-secondary-700 dark:text-secondary-300">
          {row.elapsedTime || '-'}
        </span>
      ),
    },
    {
      id: 'output',
      label: 'Output',
      minWidth: 200,
      renderCell: (row: JobExecutionHistoryItem) =>
        row.output ? (
          <TextTruncate text={row.output} maxTextLength={60} tooltipVisiable={true} />
        ) : (
          <span className="text-secondary-400 text-xs">-</span>
        ),
    },
    {
      id: 'failureNotes',
      label: 'Failure Notes',
      minWidth: 200,
      renderCell: (row: JobExecutionHistoryItem) =>
        row.failureNotes ? (
          <TextTruncate text={row.failureNotes} maxTextLength={60} tooltipVisiable={true} />
        ) : (
          <span className="text-secondary-400 text-xs">-</span>
        ),
    },
    {
      id: 'actions',
      label: 'Logs',
      minWidth: 100,
      align: 'right',
      actions: [
        {
          actionIcon: <Terminal className="w-4 h-4 text-primary-600" />,
          actionLabel: 'View Logs',
          actionName: 'viewLogs',
          onClick: (row: JobExecutionHistoryItem) => () => handleOpenViewer(row),
        },
      ],
    },
  ];

  return (
    <div
      className={
        embedded
          ? 'w-full pb-12 font-sans'
          : 'w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 pb-12 font-sans -mt-2'
      }
    >
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-4">
        <div>
          <h2 className="text-lg font-semibold text-secondary-900 dark:text-white flex items-center gap-2">
            <Clock className="w-5 h-5 text-primary-600" />
            Execution History
          </h2>
          <p className="text-xs text-secondary-500">
            Past job runs, durations, output logs, and failure details
          </p>
        </div>
        <Button
          variant="outlined"
          size="sm"
          onClick={loadExecutions}
          className="inline-flex items-center gap-1.5"
        >
          <RefreshCw className="w-3.5 h-3.5" />
          <span>Refresh History</span>
        </Button>
      </div>

      <DataTable
        name="Execution Runs"
        columns={columns}
        keyColumn="hash"
        loading={loading}
        pagingResult={pagingResult}
        pagingOptions={{
          pageIndex,
          pageSize,
          orderBy: '-startedAt',
          rowsPerPageOptions: [10, 25, 50],
          onPageChange: (newPage, newPageSize) => {
            setPageIndex(newPage);
            setPageSize(newPageSize);
          },
        }}
        onRowClickCallback={(row: JobExecutionHistoryItem) => handleOpenViewer(row)}
        emptyStateTitle="No execution history yet"
        emptyStateDescription="Run or replay this job to record execution logs and outputs."
      />

      <Modal
        isOpen={Boolean(selectedRun)}
        onClose={() => setSelectedRun(null)}
        maxWidth="xl"
        title={
          selectedRun ? (
            <div className="flex items-center gap-3">
              <Terminal className="w-5 h-5 text-primary-600" />
              <span>Execution Log Details</span>
              <JobStatusBadge status={(selectedRun.executionStatus || 'PENDING') as any} />
            </div>
          ) : (
            'Execution Log Details'
          )
        }
        footer={
          <Button variant="outlined" onClick={() => setSelectedRun(null)}>
            Close
          </Button>
        }
      >
        {selectedRun && (
          <div className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 p-3 rounded-lg bg-secondary-50 dark:bg-secondary-900/50 border border-secondary-200 dark:border-secondary-800 text-xs">
              <div>
                <div className="text-secondary-500 uppercase tracking-wider font-medium">Started At</div>
                <div className="mt-0.5 font-mono text-secondary-900 dark:text-secondary-100">
                  {DataTypeDisplayer.formatDate(selectedRun.startedAt)}
                </div>
              </div>
              <div>
                <div className="text-secondary-500 uppercase tracking-wider font-medium">Ended At</div>
                <div className="mt-0.5 font-mono text-secondary-900 dark:text-secondary-100">
                  {DataTypeDisplayer.formatDate(selectedRun.endedAt)}
                </div>
              </div>
              <div>
                <div className="text-secondary-500 uppercase tracking-wider font-medium">Duration</div>
                <div className="mt-0.5 font-mono text-secondary-900 dark:text-secondary-100">
                  {selectedRun.elapsedTime || '-'}
                </div>
              </div>
            </div>

            {/* Expandable Output Section */}
            <div className="rounded-lg border border-secondary-200 dark:border-secondary-800 overflow-hidden">
              <div className="flex items-center justify-between px-3 py-2 bg-secondary-50 dark:bg-secondary-900/60 border-b border-secondary-200 dark:border-secondary-800">
                <button
                  type="button"
                  onClick={() => setOutputExpanded((prev) => !prev)}
                  className="flex items-center gap-2 text-sm font-medium text-secondary-900 dark:text-white"
                >
                  {outputExpanded ? (
                    <ChevronDown className="w-4 h-4 text-secondary-500" />
                  ) : (
                    <ChevronRight className="w-4 h-4 text-secondary-500" />
                  )}
                  <Terminal className="w-4 h-4 text-primary-600" />
                  <span>Output</span>
                </button>
                {selectedRun.output && (
                  <button
                    type="button"
                    onClick={() => handleCopy(selectedRun.output || '', 'output')}
                    className="inline-flex items-center gap-1 text-xs text-secondary-600 hover:text-secondary-900 dark:text-secondary-300"
                  >
                    {copiedSection === 'output' ? (
                      <>
                        <Check className="w-3.5 h-3.5 text-emerald-600" />
                        <span>Copied</span>
                      </>
                    ) : (
                      <>
                        <Copy className="w-3.5 h-3.5" />
                        <span>Copy</span>
                      </>
                    )}
                  </button>
                )}
              </div>
              {outputExpanded && (
                <pre className="p-3 text-xs font-mono bg-secondary-50 dark:bg-secondary-900 text-secondary-900 dark:text-secondary-100 overflow-x-auto max-h-72 whitespace-pre-wrap break-words">
                  {selectedRun.output || 'No output recorded for this execution.'}
                </pre>
              )}
            </div>

            {/* Expandable Error Details Section */}
            <div className="rounded-lg border border-secondary-200 dark:border-secondary-800 overflow-hidden">
              <div className="flex items-center justify-between px-3 py-2 bg-secondary-50 dark:bg-secondary-900/60 border-b border-secondary-200 dark:border-secondary-800">
                <button
                  type="button"
                  onClick={() => setErrorExpanded((prev) => !prev)}
                  className="flex items-center gap-2 text-sm font-medium text-secondary-900 dark:text-white"
                >
                  {errorExpanded ? (
                    <ChevronDown className="w-4 h-4 text-secondary-500" />
                  ) : (
                    <ChevronRight className="w-4 h-4 text-secondary-500" />
                  )}
                  <AlertTriangle className="w-4 h-4 text-error-600" />
                  <span>Error Details</span>
                </button>
                {selectedRun.failureNotes && (
                  <button
                    type="button"
                    onClick={() => handleCopy(selectedRun.failureNotes || '', 'error')}
                    className="inline-flex items-center gap-1 text-xs text-secondary-600 hover:text-secondary-900 dark:text-secondary-300"
                  >
                    {copiedSection === 'error' ? (
                      <>
                        <Check className="w-3.5 h-3.5 text-emerald-600" />
                        <span>Copied</span>
                      </>
                    ) : (
                      <>
                        <Copy className="w-3.5 h-3.5" />
                        <span>Copy</span>
                      </>
                    )}
                  </button>
                )}
              </div>
              {errorExpanded && (
                <pre className="p-3 text-xs font-mono bg-red-50 dark:bg-red-950 text-red-900 dark:text-red-100 overflow-x-auto max-h-72 whitespace-pre-wrap break-words">
                  {selectedRun.failureNotes || 'No errors recorded for this execution.'}
                </pre>
              )}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
};

export default JobExecutionHistory;
