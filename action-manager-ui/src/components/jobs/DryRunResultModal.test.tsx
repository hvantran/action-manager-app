import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import { DryRunResultModal } from './DryRunResultModal';

describe('DryRunResultModal', () => {
  it('renders loading state while executing dry-run', () => {
    render(
      <DryRunResultModal
        isOpen={true}
        onClose={jest.fn()}
        loading={true}
        result={null}
      />
    );

    expect(screen.getByText('Executing dry-run...')).toBeInTheDocument();
  });

  it('renders formatted output and duration on success', () => {
    render(
      <DryRunResultModal
        isOpen={true}
        onClose={jest.fn()}
        loading={false}
        result={{
          jobName: 'sample-job',
          status: 'SUCCESS',
          result: { count: 42 },
          elapsedTimeMs: 125,
        }}
      />
    );

    expect(screen.getByText('sample-job')).toBeInTheDocument();
    expect(screen.getByText('125 ms')).toBeInTheDocument();
    expect(screen.getByText(/"count": 42/)).toBeInTheDocument();
  });

  it('renders error details and expandable stack trace on failure', () => {
    render(
      <DryRunResultModal
        isOpen={true}
        onClose={jest.fn()}
        loading={false}
        result={{
          jobName: 'failing-job',
          status: 'FAILURE',
          elapsedTimeMs: 42,
          errorMessage: 'ReferenceError: foo is not defined',
          stackTrace: 'java.lang.RuntimeException: ReferenceError: foo is not defined\n\tat Main.run',
        }}
      />
    );

    expect(screen.getByText('ReferenceError: foo is not defined')).toBeInTheDocument();
    fireEvent.click(screen.getByText('Stack Trace'));
    expect(screen.getByText(/java\.lang\.RuntimeException/)).toBeInTheDocument();
  });
});
