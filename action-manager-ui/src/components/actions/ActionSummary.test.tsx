import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import ActionSummary from './ActionSummary';
import { ActionAPI } from '../AppConstants';

describe('ActionSummary', () => {
  beforeEach(() => {
    localStorage.clear();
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

  it('renders ActionSummaryTemplate with heading, Workspace, Cards, List and status filter tabs', async () => {
    render(
      <MemoryRouter>
        <ActionSummary />
      </MemoryRouter>
    );

    expect(await screen.findByText('Lazada Price Poller')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Actions' })).toBeInTheDocument();
    expect(
      screen.getByText('Manage action lifecycles, monitor job health, and trigger runs.')
    ).toBeInTheDocument();
    expect(screen.getByRole('radio', { name: /Workspace/i })).toBeInTheDocument();
    expect(screen.getByRole('radio', { name: /Cards/i })).toHaveAttribute('aria-checked', 'true');
    expect(screen.getByRole('radio', { name: /List/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Initial/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Active/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Paused/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Archived/i })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: /Deleted/i })).toBeInTheDocument();
  });

  it('switches between Workspace, Cards, and List views and filters by status', async () => {
    render(
      <MemoryRouter>
        <ActionSummary />
      </MemoryRouter>
    );

    await screen.findAllByText('Lazada Price Poller');

    fireEvent.click(screen.getByRole('radio', { name: /Cards/i }));
    expect(screen.getByText('1 action')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('tab', { name: /Paused/i }));
    await waitFor(() => {
      expect(ActionAPI.loadActionSummarysAsync).toHaveBeenLastCalledWith(
        0,
        12,
        'status',
        expect.anything(),
        expect.any(Function),
        'PAUSED'
      );
    });
  });

  it('orders by column when clicking sortable column headers in List view', async () => {
    render(
      <MemoryRouter>
        <ActionSummary />
      </MemoryRouter>
    );

    await screen.findAllByText('Lazada Price Poller');

    fireEvent.click(screen.getByRole('radio', { name: /List/i }));
    const nameHeader = await screen.findByText('Name');
    fireEvent.click(nameHeader);

    await waitFor(() => {
      expect(ActionAPI.loadActionSummarysAsync).toHaveBeenLastCalledWith(
        0,
        12,
        'name',
        expect.anything(),
        expect.any(Function),
        undefined
      );
    });
  });
});
