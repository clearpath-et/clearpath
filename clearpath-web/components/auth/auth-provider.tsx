"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import {
  loadSession,
  logoutSession,
  type AuthStatus,
  type AuthUser,
  type SessionResult,
} from "@/lib/auth";

type AuthContextValue = {
  status: AuthStatus;
  user: AuthUser | null;
  error: string | null;
  refresh: () => Promise<void>;
  logout: () => Promise<void>;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<AuthStatus>("loading");
  const [user, setUser] = useState<AuthUser | null>(null);
  const [error, setError] = useState<string | null>(null);

  const applySession = useCallback((session: SessionResult) => {
    if (session.status === "authenticated") {
      setUser(session.user);
      setError(null);
      setStatus("authenticated");
      return;
    }
    setUser(null);
    if (session.status === "error") {
      setError(session.message);
      setStatus("error");
      return;
    }
    setError(session.message);
    setStatus("unauthenticated");
  }, []);

  const refresh = useCallback(async () => {
    setStatus("loading");
    setError(null);
    applySession(await loadSession());
  }, [applySession]);

  const logout = useCallback(async () => {
    await logoutSession();
    setUser(null);
    setError(null);
    setStatus("unauthenticated");
  }, []);

  useEffect(() => {
    let active = true;
    loadSession().then((session) => {
      if (active) applySession(session);
    });
    return () => {
      active = false;
    };
  }, [applySession]);

  const value = useMemo(
    () => ({ status, user, error, refresh, logout }),
    [status, user, error, refresh, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const value = useContext(AuthContext);
  if (!value) {
    throw new Error("useAuth must be used inside AuthProvider.");
  }
  return value;
}
