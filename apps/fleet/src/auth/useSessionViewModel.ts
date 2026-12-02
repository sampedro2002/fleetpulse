import { useCallback, useRef } from "react";
import { useAuth } from "react-oidc-context";

export type SessionStatus = "loading" | "authenticated" | "unauthenticated" | "error";

export interface SessionViewModel {
  status: SessionStatus;
  userName: string | null;
  roles: string[];
  accessToken: string | null;
  /** Error message from the OIDC provider, when status is "error". */
  error: string | null;
  signIn: () => Promise<void>;
  signOut: () => Promise<void>;
}

interface KeycloakProfile {
  name?: unknown;
  preferred_username?: unknown;
  email?: unknown;
  realm_access?: { roles?: unknown };
}

function nonEmpty(value: unknown): string | null {
  return typeof value === "string" && value.length > 0 ? value : null;
}

export function useSessionViewModel(): SessionViewModel {
  const auth = useAuth();

  // Keep the latest auth context in a ref so the callbacks stay referentially stable.
  const authRef = useRef(auth);
  authRef.current = auth;

  const status: SessionStatus = auth.isLoading
    ? "loading"
    : auth.error
      ? "error"
      : auth.isAuthenticated
        ? "authenticated"
        : "unauthenticated";

  const profile = (auth.user?.profile ?? {}) as KeycloakProfile;
  const userName = nonEmpty(profile.name) ?? nonEmpty(profile.preferred_username) ?? nonEmpty(profile.email);
  const realmRoles = profile.realm_access?.roles;
  const roles = Array.isArray(realmRoles) ? realmRoles.filter((role): role is string => typeof role === "string") : [];

  const signIn = useCallback(() => authRef.current.signinRedirect(), []);
  const signOut = useCallback(() => authRef.current.signoutRedirect(), []);

  return {
    status,
    userName,
    roles,
    accessToken: auth.user?.access_token ?? null,
    error: auth.error ? auth.error.message : null,
    signIn,
    signOut,
  };
}
