import React, { useState } from 'react';
import { Modal, Button, JobStatusBadge } from '@hvantran/ui-component-library';
import {
  Terminal,
  AlertTriangle,
  Clock,
  Copy,
  Check,
  Loader2,
  ChevronDown,
  ChevronRight,
} from 'lucide-react';
import { DryRunResult } from '../AppConstants';

export interface DryRunResultModalProps {
  isOpen: boolean;
  onClose: () => void;
  loading: boolean;
  result: DryRunResult | null;
  requestError?: string | null;
}

const formatResultPayload = (payload: unknown): string => {
  if (payload === null || payload === undefined) {
    return '';
  }
  if (typeof payload === 'string') {
    return payload;
  }
  try {
    return JSON.stringify(payload, null, 2);
  } catch {
    return String(payload);
  }
};

export const DryRunResultModal: React.FC<DryRunResultModalProps> = ({
  isOpen,
  onClose,
  loading,
  result,
  requestError,
}) => {
  const [copiedSection, setCopiedSection] = useState<'output' | 'error' | null>(null);
  const [stackExpanded, setStackExpanded] = useState(false);

  const formattedOutput = formatResultPayload(result?.result);
  const effectiveError = requestError || result?.errorMessage || '';
  const hasFailure = Boolean(requestError) || result?.status === 'FAILURE';

  const handleCopy = (text: string, section: 'output' | 'error') => {
    if (navigator?.clipboard?.writeText) {
      navigator.clipboard.writeText(text);
    }
    setCopiedSection(section);
    setTimeout(() => setCopiedSection(null), 2000);
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      maxWidth="xl"
      title={
        <div className="flex items-center gap-3">
          <Terminal className="w-5 h-5 text-primary-600" />
          <span>Dry-Run Result</span>
          {!loading && result && <JobStatusBadge status={result.status as any} />}
          {!loading && !result && requestError && <JobStatusBadge status={'FAILURE' as any} />}
        </div>
      }
      footer={
        <Button variant="outlined" onClick={onClose}>
          Close
        </Button>
      }
    >
      {loading ? (
        <div
          className="flex flex-col items-center justify-center py-10 gap-3 text-secondary-600 dark:text-secondary-300"
          role="status"
          aria-live="polite"
        >
          <Loader2 className="w-7 h-7 animate-spin text-primary-600" />
          <span className="text-sm font-medium">Executing dry-run...</span>
        </div>
      ) : (
        <div className="space-y-4">
          {result && (
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 p-3 rounded-lg bg-secondary-50 dark:bg-secondary-900/50 border border-secondary-200 dark:border-secondary-800 text-xs">
              <div>
                <div className="text-secondary-500 uppercase tracking-wider font-medium">Job</div>
                <div className="mt-0.5 font-mono text-secondary-900 dark:text-secondary-100 truncate">
                  {result.jobName || '-'}
                </div>
              </div>
              <div>
                <div className="text-secondary-500 uppercase tracking-wider font-medium">Status</div>
                <div className="mt-0.5 font-mono text-secondary-900 dark:text-secondary-100">
                  {result.status}
                </div>
              </div>
              <div>
                <div className="text-secondary-500 uppercase tracking-wider font-medium flex items-center gap-1">
                  <Clock className="w-3.5 h-3.5" />
                  <span>Duration</span>
                </div>
                <div className="mt-0.5 font-mono text-secondary-900 dark:text-secondary-100">
                  {result.elapsedTimeMs} ms
                </div>
              </div>
            </div>
          )}

          {!hasFailure || formattedOutput ? (
            <div className="rounded-lg border border-secondary-200 dark:border-secondary-800 overflow-hidden">
              <div className="flex items-center justify-between px-3 py-2 bg-secondary-50 dark:bg-secondary-900/60 border-b border-secondary-200 dark:border-secondary-800">
                <div className="flex items-center gap-2 text-sm font-medium text-secondary-900 dark:text-white">
                  <Terminal className="w-4 h-4 text-primary-600" />
                  <span>Output</span>
                </div>
                {formattedOutput && (
                  <button
                    type="button"
                    onClick={() => handleCopy(formattedOutput, 'output')}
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
              <pre className="p-3 text-xs font-mono bg-secondary-50 dark:bg-secondary-900 text-secondary-900 dark:text-secondary-100 overflow-x-auto max-h-72 whitespace-pre-wrap break-words">
                {formattedOutput || 'No output returned.'}
              </pre>
            </div>
          ) : null}

          {hasFailure && (
            <div className="rounded-lg border border-red-200 dark:border-red-900 overflow-hidden">
              <div className="flex items-center justify-between px-3 py-2 bg-red-50 dark:bg-red-950/60 border-b border-red-200 dark:border-red-900">
                <div className="flex items-center gap-2 text-sm font-medium text-red-900 dark:text-red-100">
                  <AlertTriangle className="w-4 h-4 text-error-600" />
                  <span>Error Details</span>
                </div>
                {effectiveError && (
                  <button
                    type="button"
                    onClick={() =>
                      handleCopy(
                        result?.stackTrace ? `${effectiveError}\n\n${result.stackTrace}` : effectiveError,
                        'error'
                      )
                    }
                    className="inline-flex items-center gap-1 text-xs text-red-700 hover:text-red-900 dark:text-red-200"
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
              <pre className="p-3 text-xs font-mono bg-red-50 dark:bg-red-950 text-red-900 dark:text-red-100 overflow-x-auto max-h-60 whitespace-pre-wrap break-words">
                {effectiveError || 'Dry run failed with an unknown error.'}
              </pre>
              {result?.stackTrace && (
                <div className="border-t border-red-200 dark:border-red-900">
                  <button
                    type="button"
                    onClick={() => setStackExpanded((prev) => !prev)}
                    className="w-full flex items-center gap-2 px-3 py-2 text-xs font-medium text-red-800 dark:text-red-200 bg-red-50/70 dark:bg-red-950/40 hover:bg-red-100/70"
                  >
                    {stackExpanded ? (
                      <ChevronDown className="w-3.5 h-3.5" />
                    ) : (
                      <ChevronRight className="w-3.5 h-3.5" />
                    )}
                    <span>Stack Trace</span>
                  </button>
                  {stackExpanded && (
                    <pre className="p-3 text-xs font-mono bg-red-50 dark:bg-red-950 text-red-900 dark:text-red-100 overflow-x-auto max-h-64 whitespace-pre-wrap break-words border-t border-red-200 dark:border-red-900">
                      {result.stackTrace}
                    </pre>
                  )}
                </div>
              )}
            </div>
          )}
        </div>
      )}
    </Modal>
  );
};

export default DryRunResultModal;
