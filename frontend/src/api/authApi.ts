import { AuthUser, AuthUserRole } from './authStorage';
import { resolveApiUrl } from './httpClient';

export type LoginResponse = {
  token: string;
  username: string;
  role: AuthUserRole;
  displayName: string;
};

export async function login(username: string, password: string): Promise<LoginResponse> {
  const res = await fetch(resolveApiUrl('/api/auth/login'), {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password }),
  });
  const text = await res.text();
  if (!res.ok) {
    let message = 'Login failed';
    try {
      const body = JSON.parse(text) as { message?: string };
      if (body.message) message = body.message;
    } catch {
      if (text) message = text;
    }
    throw new Error(message);
  }
  return JSON.parse(text) as LoginResponse;
}

export function toAuthUser(response: LoginResponse): AuthUser {
  return {
    username: response.username,
    role: response.role,
    displayName: response.displayName,
  };
}
