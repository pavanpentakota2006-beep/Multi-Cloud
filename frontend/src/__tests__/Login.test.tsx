import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { Login } from '../pages/Login';

vi.mock('../services/authService', () => ({
  authService: {
    login: vi.fn(),
    register: vi.fn(),
    me: vi.fn().mockRejectedValue(new Error('No token')),
  },
}));

describe('Login Page', () => {
  it('renders CloudPulse AI login form and demo RBAC quick access roles', () => {
    render(
      <AuthProvider>
        <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
          <Login />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(screen.getByText('CloudPulse AI')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Sign In/i })).toBeInTheDocument();
    expect(screen.getByText(/admin@cloudpulse.ai/i)).toBeInTheDocument();
    expect(screen.getByText(/devops@cloudpulse.ai/i)).toBeInTheDocument();
  });
});
