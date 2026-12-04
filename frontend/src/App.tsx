import React, { useEffect, useState } from 'react';
import { bootstrapDemoClaim, getClaim } from './api/bootstrapApi';
import { AuthUser, clearAuthSession, getAuthUser, isAuthenticated } from './api/authStorage';
import { toUserMessage } from './api/httpClient';
import { ApplicantWorkspacePage } from './pages/ApplicantWorkspacePage';
import { ApproverPage } from './pages/ApproverPage';
import { AccountsPage } from './pages/AccountsPage';
import { LoginPage } from './pages/LoginPage';
import { BootstrapClaimResponse } from './types/claimWorkflow.types';

export default function App() {
  const [authUser, setAuthUser] = useState<AuthUser | null>(() => (isAuthenticated() ? getAuthUser() : null));
  const [claim, setClaim] = useState<BootstrapClaimResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const refreshClaim = async (claimId?: number): Promise<BootstrapClaimResponse | null> => {
    if (authUser?.role === 'APPLICANT') return null;
    const targetId = claimId ?? claim?.claimId;
    if (!targetId) return null;
    try {
      const latest = await getClaim(targetId);
      setClaim(latest);
      setError(null);
      return latest;
    } catch (e) {
      setError(toUserMessage(e, 'Failed to refresh claim state'));
      return null;
    }
  };

  const loadWorkspace = async () => {
    if (authUser?.role === 'APPLICANT') return;
    setLoading(true);
    setError(null);
    try {
      const data = await bootstrapDemoClaim();
      setClaim(data);
    } catch (e) {
      setError(toUserMessage(e, 'Failed to load workspace'));
      setClaim(null);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (!authUser) {
      setClaim(null);
      return;
    }
    if (authUser.role === 'APPLICANT') {
      setLoading(false);
      setClaim(null);
      setError(null);
      return;
    }
    void loadWorkspace();
  }, [authUser?.username, authUser?.role]);

  const handleLogout = () => {
    clearAuthSession();
    setAuthUser(null);
    setClaim(null);
    setError(null);
  };

  if (!authUser) {
    return <LoginPage onLoginSuccess={user => setAuthUser(user)} />;
  }

  if (loading) {
    return <div className="container"><div className="card">Loading workspace...</div></div>;
  }

  if (authUser.role !== 'APPLICANT' && error) {
    return (
      <div className="container stack">
        <div className="notice err">{error}</div>
        <button type="button" className="secondary" onClick={() => void loadWorkspace()}>Retry</button>
        <button type="button" className="secondary" onClick={handleLogout}>Logout</button>
      </div>
    );
  }

  if (authUser.role !== 'APPLICANT' && !claim) {
    return <div className="container"><div className="card">Preparing workspace...</div></div>;
  }

  const roleLabel = authUser.role === 'APPLICANT' ? 'Applicant' : authUser.role === 'APPROVER' ? 'Approver' : 'Accounts';

  return (
    <div className="container stack">
      <div className="between">
        <div>
          <h1 style={{ margin: 0 }}>Expense Claim AI Agent</h1>
          <div className="small">
            Signed in as {authUser.displayName} ({authUser.username}) · Role {roleLabel}
            {authUser.role !== 'APPLICANT' && claim && (
              <> · Claim {claim.claimNo} · Status {claim.status} · Version {claim.version}</>
            )}
          </div>
        </div>
        <div className="row">
          {authUser.role !== 'APPLICANT' && (
            <button type="button" className="secondary" onClick={() => void refreshClaim()}>
              Refresh Claim State
            </button>
          )}
          <button type="button" className="secondary" onClick={handleLogout}>Logout</button>
        </div>
      </div>

      {authUser.role === 'APPLICANT' && <ApplicantWorkspacePage />}
      {authUser.role === 'APPROVER' && claim && (
        <ApproverPage initialClaimId={claim.claimId} onChanged={async () => { await refreshClaim(claim.claimId); }} />
      )}
      {authUser.role === 'ACCOUNTS' && claim && (
        <AccountsPage initialClaimId={claim.claimId} onChanged={async () => { await refreshClaim(claim.claimId); }} />
      )}
    </div>
  );
}
