import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import App from './App';

describe('App', () => {
  it('renders Get started heading and counter button', () => {
    render(<App />);
    expect(screen.getByText(/Get started/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /count is/i })).toBeInTheDocument();
  });
});
