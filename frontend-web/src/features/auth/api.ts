import { apiRequest } from "@/shared/api/client";
import type { AuthCredentials, AuthResponse, CurrentUser } from "./types";

export function registerUser(credentials: AuthCredentials) {
    return apiRequest<AuthResponse>("/api/auth/register", {
        method: "POST",
        body: credentials,
    });
}

export function loginUser(credentials: AuthCredentials) {
    return apiRequest<AuthResponse>("/api/auth/login", {
        method: "POST",
        body: credentials,
    });
}

export function getCurrentUser() {
    return apiRequest<CurrentUser>("/api/users/me");
}