import React from 'react';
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
      output: JSON.stringify({ status: 'ok', processed: 12 }, null, 2),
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
      failureNotes: 'Connection timeout while calling upstream endpoint',
      startedAt: 1699999000000,
      endedAt: 1699999005000,
      elapsedTime: '00:00:05.000',
      elapsedTimeMs: 5000,
      createdAt: 1699999000000,
      updatedAt: 1699999005000,
    },
  ],
};

export default {
  title: 'Organisms/JobExecutionHistory',
  component: JobExecutionHistory,
};

export const Default = () => (
  <JobExecutionHistory
    jobId="job-1"
    restClient={mockRestClient}
    initialExecutions={sampleExecutions}
  />
);

export const Empty = () => (
  <JobExecutionHistory
    jobId="job-1"
    restClient={mockRestClient}
    initialExecutions={{ totalElements: 0, content: [] }}
  />
);
