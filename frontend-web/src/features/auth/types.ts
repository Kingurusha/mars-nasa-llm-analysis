export type AuthCredentials = {
    username: string;
    password: string;
};

export type AuthResponse = {
    userId: string;
    username: string;
    token: string;
};

export type CurrentUser = {
    id: string;
    username: string;
    createdAt: string;
};