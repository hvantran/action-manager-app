import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import { JobExecutionHistory } from './JobExecutionHistory';
import { RestClient } from '../GenericConstants';

const mockRestClient = new RestClient(() => {});

const sampleExecutions = {
  totalElements: 2,
  content: [
    {
      hash: 'exec-1',
      jobId: 'job-1',
      actionId: 'action-1',
      state: 'COMPLETED',
      executionStatus: 'SUCCESS',
      output: '{"count": 42}',
      startedAt: 1700000000000,
      endedAt: 1700000001500,
      elapsedTime: '00:00:01.500',
      elapsedTimeMs: 1500,
      createdAt: 1700000000000,
      updatedAt: 1700000001500,
    },
    {
      hash: 'exec-2',
      jobId: 'job-1',
      actionId: 'action-1',
      state: 'COMPLETED',
      executionStatus: 'FAILURE',
      failureNotes: 'Upstream timeout error',
      startedAt: 1699999000000,
      endedAt: 1699999005000,
      elapsedTime: '00:00:05.000',
      elapsedTimeMs: 5000,
      createdAt: 1699999000000,
      updatedAt: 1699999005000,
    },
  ],
};

describe('JobExecutionHistory', () => {
  it('renders execution history rows with status and duration', () => {
    render(
      <JobExecutionHistory
        jobId="job-1"
        restClient={mockRestClient}
        initialExecutions={sampleExecutions}
      />
    );

    expect(screen.getByText('Execution History')).toBeInTheDocument();
    expect(screen.getByText('00:00:01.500')).toBeInTheDocument();
    expect(screen.getByText('00:00:05.000')).toBeInTheDocument();
  });

  it('opens log viewer modal when clicking a run row', () => {
    render(
      <JobExecutionHistory
        jobId="job-1"
        restClient={mockRestClient}
        initialExecutions={sampleExecutions}
      />
    );

    fireEvent.click(screen.getByText('00:00:05.000'));

    expect(screen.getByText('Execution Log Details')).toBeInTheDocument();
    expect(screen.getAllByText('Upstream timeout error').length).toBeGreaterThanOrEqual(2);
  });
});
