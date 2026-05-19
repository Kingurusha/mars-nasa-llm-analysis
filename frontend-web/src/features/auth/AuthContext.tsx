import {
    useCallback,
    useEffect,
    useMemo,
    useState,
    type ReactNode,
} from "react";
import { useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";

import { AUTH_UNAUTHORIZED_EVENT } from "@/shared/api/client";
import { clearAuthToken, getAuthToken, setAuthToken } from "./storage";
import { getCurrentUser, loginUser, registerUser } from "./api";
import type { AuthCredentials, CurrentUser } from "./types";
import {
    AuthContext,
    type AuthContextValue,
} from "@/features/auth/auth-context";

type AuthProviderProps = {
    children: ReactNode;
};

export function AuthProvider({ children }: AuthProviderProps) {
    const queryClient = useQueryClient();

    const [token, setTokenState] = useState<string | null>(() => getAuthToken());
    const [user, setUser] = useState<CurrentUser | null>(null);
    const [isLoading, setIsLoading] = useState(true);

    const clearSession = useCallback(() => {
        clearAuthToken();
        setTokenState(null);
        setUser(null);
        queryClient.clear();
    }, [queryClient]);

    const logout = useCallback(() => {
        clearSession();
    }, [clearSession]);

    useEffect(() => {
        let isMounted = true;

        async function restoreSession() {
            const storedToken = getAuthToken();

            if (!storedToken) {
                if (isMounted) {
                    setIsLoading(false);
                }

                return;
            }

            try {
                const currentUser = await getCurrentUser();

                if (isMounted) {
                    setTokenState(storedToken);
                    setUser(currentUser);
                }
            } catch {
                if (isMounted) {
                    clearSession();
                }
            } finally {
                if (isMounted) {
                    setIsLoading(false);
                }
            }
        }

        restoreSession();

        return () => {
            isMounted = false;
        };
    }, [clearSession]);

    useEffect(() => {
        function handleUnauthorized() {
            clearSession();
            toast.error("Session expired, please log in again");
        }

        window.addEventListener(AUTH_UNAUTHORIZED_EVENT, handleUnauthorized);

        return () => {
            window.removeEventListener(AUTH_UNAUTHORIZED_EVENT, handleUnauthorized);
        };
    }, [clearSession]);

    const login = useCallback(async (credentials: AuthCredentials) => {
        const response = await loginUser(credentials);

        setAuthToken(response.token);
        setTokenState(response.token);

        const currentUser = await getCurrentUser();
        setUser(currentUser);
    }, []);

    const register = useCallback(async (credentials: AuthCredentials) => {
        const response = await registerUser(credentials);

        setAuthToken(response.token);
        setTokenState(response.token);

        const currentUser = await getCurrentUser();
        setUser(currentUser);
    }, []);

    const value = useMemo<AuthContextValue>(
        () => ({
            user,
            token,
            isLoading,
            isAuthenticated: Boolean(token && user),
            login,
            register,
            logout,
        }),
        [user, token, isLoading, login, register, logout]
    );

    return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}