import { useState, useEffect, useCallback } from 'react';
import { STATISTICS_API_URL } from '../components/AppConstants';

export interface FailingJobMetric {
  jobId: string;
  jobName: string;
  actionId: string;
  actionName: string;
  failureNotes?: string;
  elapsedTimeMs: number;
  updatedAt: number;
}

export interface FailingActionMetric {
  actionId: string;
  actionName: string;
  failedJobsCount: number;
  totalJobsCount: number;
}

export interface StatisticsSummary {
  totalActions: number;
  totalJobs: number;
  successJobs: number;
  failedJobs: number;
  pendingJobs: number;
  processingJobs: number;
  averageElapsedTimeMs: number;
  averageElapsedTime: string;
  recentFailingJobs: FailingJobMetric[];
  topFailingActions: FailingActionMetric[];
  timestamp: string;
}

export const useStatisticsSummary = (pollInterval = 30000) => {
  const [summary, setSummary] = useState<StatisticsSummary | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const fetchSummary = useCallback(async () => {
    setLoading(true);
    try {
      const response = await fetch(`${STATISTICS_API_URL}/summary`, {
        method: 'GET',
        headers: {
          Accept: 'application/json',
        },
        credentials: 'include',
      });

      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`);
      }

      const data: StatisticsSummary = await response.json();
      setSummary(data);
      setError(null);
    } catch (err) {
      console.error('Failed to fetch statistics summary', err);
      setError('Failed to load statistics summary');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchSummary();
    if (pollInterval > 0) {
      const interval = setInterval(fetchSummary, pollInterval);
      return () => clearInterval(interval);
    }
    return undefined;
  }, [fetchSummary, pollInterval]);

  return { summary, loading, error, refresh: fetchSummary };
};
