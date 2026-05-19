import { createContext } from "react";

import type { AuthCredentials, CurrentUser } from "./types";

export type AuthContextValue = {
    user: CurrentUser | null;
    token: string | null;
    isLoading: boolean;
    isAuthenticated: boolean;
    login: (credentials: AuthCredentials) => Promise<void>;
    register: (credentials: AuthCredentials) => Promise<void>;
    logout: () => void;
};

export const AuthContext = createContext<AuthContextValue | null>(null);