import React from 'react';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import StatisticsDashboard from './StatisticsDashboard';

const mockNavigate = jest.fn();

jest.mock('react-router-dom', () => ({
  ...jest.requireActual('react-router-dom'),
  useNavigate: () => mockNavigate,
}));

describe('StatisticsDashboard', () => {
  beforeEach(() => {
    mockNavigate.mockReset();
    (window as any)._env_ = {
      REACT_APP_ACTION_MANAGER_BACKEND_URL: 'http://localhost:6081/api/action-manager',
    };
  });

  afterEach(() => {
    jest.restoreAllMocks();
  });

  it('renders aggregated job counts, average duration, and links to failing jobs', async () => {
    const mockSummary = {
      totalActions: 3,
      totalJobs: 15,
      successJobs: 10,
      failedJobs: 2,
      pendingJobs: 2,
      processingJobs: 1,
      averageElapsedTimeMs: 1450,
      averageElapsedTime: '00:00:01.450',
      recentFailingJobs: [
        {
          jobId: 'job-1',
          jobName: 'Fetch Lazada Price',
          actionId: 'act-1',
          actionName: 'Lazada Poller',
          failureNotes: 'HTTP 503 Service Unavailable',
          elapsedTimeMs: 2100,
          updatedAt: 1700000000000,
        },
      ],
      topFailingActions: [
        {
          actionId: 'act-1',
          actionName: 'Lazada Poller',
          failedJobsCount: 2,
          totalJobsCount: 5,
        },
      ],
      timestamp: '2026-11-30T01:00:00Z',
    };

    jest.spyOn(global, 'fetch').mockResolvedValue({
      ok: true,
      json: async () => mockSummary,
    } as Response);

    render(
      <MemoryRouter>
        <StatisticsDashboard />
      </MemoryRouter>
    );

    expect(await screen.findByText('00:00:01.450')).toBeInTheDocument();
    expect(screen.getAllByText('15').length).toBeGreaterThan(0);
    expect(screen.getAllByText('10').length).toBeGreaterThan(0);
    expect(screen.getByText('66.7% success rate')).toBeInTheDocument();
    expect(screen.getByText('Job Status Distribution')).toBeInTheDocument();
    expect(screen.getByText('Failures by Action')).toBeInTheDocument();
    expect(screen.getByText('Fetch Lazada Price')).toBeInTheDocument();
    expect(screen.getByText('HTTP 503 Service Unavailable')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /View Job/i }));
    expect(mockNavigate).toHaveBeenCalledWith('/actions/act-1/jobs/job-1');

    fireEvent.click(screen.getByRole('button', { name: /Inspect failed jobs/i }));
    expect(mockNavigate).toHaveBeenCalledWith('/jobs?status=FAILURE');
  });

  it('renders empty states when there are no failing jobs or actions', async () => {
    jest.spyOn(global, 'fetch').mockResolvedValue({
      ok: true,
      json: async () => ({
        totalActions: 1,
        totalJobs: 4,
        successJobs: 4,
        failedJobs: 0,
        pendingJobs: 0,
        processingJobs: 0,
        averageElapsedTimeMs: 500,
        averageElapsedTime: '00:00:00.500',
        recentFailingJobs: [],
        topFailingActions: [],
        timestamp: '2026-11-30T01:00:00Z',
      }),
    } as Response);

    render(
      <MemoryRouter>
        <StatisticsDashboard />
      </MemoryRouter>
    );

    expect(await screen.findByText('No failing jobs')).toBeInTheDocument();
    expect(screen.getAllByText('No failing actions').length).toBeGreaterThan(0);
  });
});
