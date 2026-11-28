import React from 'react';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import ActionDetail from './ActionDetail';
import { ActionAPI } from '../AppConstants';

describe('ActionDetail', () => {
  beforeEach(() => {
    (window as any)._env_ = {
      REACT_APP_ACTION_MANAGER_BACKEND_URL: 'http://localhost:6081/api/action-manager',
      REACT_APP_TEMPLATE_MANAGER_BACKEND_URL: 'http://localhost:6082',
      REACT_APP_KAFKA_NOTIFIER_URL: 'http://kafkanotifier.local:6089',
      REACT_APP_DEFAULT_SLACK_WEBHOOK: 'https://hooks.slack.com/services/test',
    };
    jest.spyOn(ActionAPI, 'loadActionDetailAsync').mockImplementation(
      async (_id, _rc, cb) => {
        cb({
          actionName: 'Test Action',
          actionStatus: 'ACTIVE',
          actionConfigurations: '{}',
        });
      }
    );
    jest.spyOn(ActionAPI, 'loadRelatedJobsAsync').mockImplementation(
      async (_p, _s, _o, _id, _rc, cb) => {
        cb({
          totalElements: 2,
          content: [
            {
              hash: 'job-1',
              actionHash: 'act-1',
              name: 'active-consumer-job',
              state: 'ACTIVE',
              status: 'ACTIVE',
              executionStatus: 'SUCCESS',
              hasActiveConsumer: true,
              startedAt: 1700000000,
              elapsedTime: 120,
              updatedAt: 1700000000,
            },
            {
              hash: 'job-2',
              actionHash: 'act-1',
              name: 'missing-consumer-job',
              state: 'ACTIVE',
              status: 'ACTIVE',
              executionStatus: 'SUCCESS',
              hasActiveConsumer: false,
              startedAt: 1700000000,
              elapsedTime: 100,
              updatedAt: 1700000000,
            },
          ],
        });
      }
    );
  });

  afterEach(() => {
    jest.restoreAllMocks();
  });

  it('renders Consumer column with Active and Configure states and opens notifier modal', async () => {
    render(
      <MemoryRouter initialEntries={['/actions/act-1']}>
        <Routes>
          <Route path="/actions/:actionId" element={<ActionDetail />} />
        </Routes>
      </MemoryRouter>
    );

    expect(
      await screen.findByLabelText('View Kafka consumer configuration for active-consumer-job')
    ).toBeInTheDocument();

    const configureBtn = screen.getByLabelText(
      'Create Kafka notifier for missing-consumer-job'
    );
    expect(configureBtn).toBeInTheDocument();

    fireEvent.click(configureBtn);
    expect(await screen.findByText('Create Notifier Configuration')).toBeInTheDocument();
  });
});
