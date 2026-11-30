import React from 'react';
import { useNavigate } from 'react-router-dom';
import { ActionManagerStatisticsDashboard } from '@hvantran/ui-component-library';
import { useStatisticsSummary } from '../../hooks/useStatisticsSummary';

export default function StatisticsDashboard() {
  const navigate = useNavigate();
  const { summary, loading, error, refresh } = useStatisticsSummary();

  return (
    <ActionManagerStatisticsDashboard
      summary={summary}
      loading={loading}
      error={error}
      onRefresh={refresh}
      onNavigateToJob={(actionId, jobId) => navigate(`/actions/${actionId}/jobs/${jobId}`)}
      onNavigateToAction={(actionId) => navigate(`/actions/${actionId}`)}
      onNavigateToFailingJobs={() => navigate('/jobs?status=FAILURE')}
    />
  );
}
