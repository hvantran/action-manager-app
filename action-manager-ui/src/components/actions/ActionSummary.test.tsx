import React from 'react';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import ActionSummary from './ActionSummary';
import { ActionAPI } from '../AppConstants';

describe('ActionSummary', () => {
  beforeEach(() => {
    (window as any)._env_ = {
      REACT_APP_ACTION_MANAGER_BACKEND_URL: 'http://localhost:6081/api/action-manager',
      REACT_APP_TEMPLATE_MANAGER_BACKEND_URL: 'http://localhost:6082',
    };
    jest.spyOn(ActionAPI, 'loadActionSummarysAsync').mockImplementation(
      async (_p, _s, _o, _rc, cb) => {
        cb({
          totalElements: 1,
          content: [
            {
              hash: 'act-1',
              name: 'Lazada Price Poller',
              status: 'ACTIVE',
              numberOfJobs: 10,
              numberOfSuccessJobs: 9,
              numberOfFailureJobs: 1,
              numberOfPendingJobs: 0,
              numberOfScheduleJobs: 1,
              createdAt: 1700000000,
              isFavorite: true,
            },
          ],
        });
      }
    );
    jest.spyOn(ActionAPI, 'loadRelatedJobsAsync').mockImplementation(
      async (_p, _s, _o, _t, _rc, cb) => {
        cb({ totalElements: 0, content: [] });
      }
    );
  });

  afterEach(() => {
    jest.restoreAllMocks();
  });

  it('renders ActionSummaryTemplate with Workspace, Cards, List and status filter tabs', async () => {
    render(
      <MemoryRouter>
        <ActionSummary />
      </MemoryRouter>
    );

    expect(await screen.findAllByText('Lazada Price Poller')).toHaveLength(2);
    expect(screen.getByRole('radio', { name: /Workspace/i })).toBeInTheDocument();
    expect(screen.getByRole('radio', { name: /Cards/i })).toBeInTheDocument();
    expect(screen.getByRole('radio', { name: /List/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Initial/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Active/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Paused/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Archived/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Deleted/i })).toBeInTheDocument();
  });
});
