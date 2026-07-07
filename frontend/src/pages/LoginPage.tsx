import React, { useState } from 'react';
import { login, toAuthUser } from '../api/authApi';
import { AuthUser, saveAuthSession } from '../api/authStorage';

type LoginPageProps = {
  onLoginSuccess: (user: AuthUser) => void;
};

export function LoginPage({ onLoginSuccess }: LoginPageProps) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    setLoading(true);
    setError(null);
    try {
      const response = await login(username.trim(), password);
      const user = toAuthUser(response);
      saveAuthSession(response.token, user);
      onLoginSuccess(user);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Login failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="container">
      <div className="card stack" style={{ maxWidth: 420, margin: '80px auto' }}>
        <div>
          <h1 style={{ margin: 0 }}>Expense Claim Login</h1>
          <div className="small">Internal MVP — use your assigned account</div>
        </div>

        {error && <div className="notice err">{error}</div>}

        <form className="stack" onSubmit={e => void handleSubmit(e)}>
          <div className="field">
            <label htmlFor="username">Username</label>
            <input
              id="username"
              value={username}
              onChange={e => setUsername(e.target.value)}
              autoComplete="username"
              disabled={loading}
              required
            />
          </div>
          <div className="field">
            <label htmlFor="password">Password</label>
            <input
              id="password"
              type="password"
              value={password}
              onChange={e => setPassword(e.target.value)}
              autoComplete="current-password"
              disabled={loading}
              required
            />
          </div>
          <button className="primary" type="submit" disabled={loading}>
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="small">
          Demo accounts: applicant1 / approver1 / accounts1 — password: pw123
        </div>
      </div>
    </div>
  );
}
