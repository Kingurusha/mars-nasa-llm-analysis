import { getAuthToken } from "@/features/auth/storage";
import { API_BASE_URL } from "@/shared/api/config";

export type ApiErrorResponse = {
    timestamp?: string;
    status?: number;
    error?: string;
    code?: string;
    message?: string;
    path?: string;
    details?: unknown;
};

export class ApiError extends Error {
    status: number;
    code?: string;
    path?: string;
    details?: unknown;

    constructor(params: {
        message: string;
        status: number;
        code?: string;
        path?: string;
        details?: unknown;
    }) {
        super(params.message);
        this.name = "ApiError";
        this.status = params.status;
        this.code = params.code;
        this.path = params.path;
        this.details = params.details;
    }
}

type ApiRequestOptions = {
    method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
    body?: unknown;
    signal?: AbortSignal;
    headers?: HeadersInit;
};

export const AUTH_UNAUTHORIZED_EVENT = "mars-catalog:unauthorized";

function isFormDataBody(body: unknown): body is FormData {
    return typeof FormData !== "undefined" && body instanceof FormData;
}

function isBlobBody(body: unknown): body is Blob {
    return typeof Blob !== "undefined" && body instanceof Blob;
}

function isBodyInit(body: unknown): body is BodyInit {
    return (
        typeof body === "string" ||
        body instanceof URLSearchParams ||
        isFormDataBody(body) ||
        isBlobBody(body)
    );
}

async function parseResponseBody(response: Response): Promise<unknown> {
    const contentType = response.headers.get("content-type");

    if (response.status === 204) {
        return undefined;
    }

    if (contentType?.includes("application/json")) {
        return response.json();
    }

    const text = await response.text();

    return text.length > 0 ? text : undefined;
}

async function parseApiError(response: Response): Promise<ApiError> {
    let errorBody: ApiErrorResponse | undefined;

    try {
        const parsed = await parseResponseBody(response);

        if (parsed && typeof parsed === "object") {
            errorBody = parsed as ApiErrorResponse;
        }
    } catch {
        errorBody = undefined;
    }

    return new ApiError({
        status: errorBody?.status ?? response.status,
        code: errorBody?.code,
        path: errorBody?.path,
        details: errorBody?.details ?? errorBody,
        message:
            errorBody?.message ||
            errorBody?.error ||
            `API request failed: ${response.status}`,
    });
}

export async function apiRequest<TResponse>(
    path: string,
    options: ApiRequestOptions = {}
): Promise<TResponse> {
    const token = getAuthToken();
    const headers = new Headers(options.headers);

    let requestBody: BodyInit | undefined;

    if (options.body !== undefined) {
        if (isBodyInit(options.body)) {
            requestBody = options.body;
        } else {
            requestBody = JSON.stringify(options.body);
            headers.set("Content-Type", "application/json");
        }
    }

    if (token) {
        headers.set("Authorization", `Bearer ${token}`);
    }

    const response = await fetch(`${API_BASE_URL}${path}`, {
        method: options.method ?? "GET",
        headers,
        body: requestBody,
        signal: options.signal,
    });

    if (!response.ok) {
        const apiError = await parseApiError(response);

        if (response.status === 401) {
            window.dispatchEvent(new CustomEvent(AUTH_UNAUTHORIZED_EVENT));
        }

        throw apiError;
    }

    return parseResponseBody(response) as Promise<TResponse>;
}