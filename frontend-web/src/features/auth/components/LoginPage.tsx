import {type FormEvent, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ApiError } from "@/shared/api/client";
import { useAuth } from "@/features/auth/hooks";
import { AuthPageLayout } from "./AuthPageLayout";

type LocationState = {
    from?: {
        pathname?: string;
    };
};

export function LoginPage() {
    const navigate = useNavigate();
    const location = useLocation();

    const { login } = useAuth();

    const [username, setUsername] = useState("");
    const [password, setPassword] = useState("");
    const [isSubmitting, setIsSubmitting] = useState(false);

    const from =
        (location.state as LocationState | null)?.from?.pathname ?? "/search";

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();

        const trimmedUsername = username.trim();

        if (!trimmedUsername || !password) {
            toast.error("Enter username and password");
            return;
        }

        setIsSubmitting(true);

        try {
            await login({
                username: trimmedUsername,
                password,
            });

            toast.success("Logged in");
            navigate(from, { replace: true });
        } catch (error) {
            const message =
                error instanceof ApiError
                    ? error.message
                    : "Login failed";

            toast.error(message);
        } finally {
            setIsSubmitting(false);
        }
    }

    return (
        <AuthPageLayout
            title="Log in"
            description="Enter your account credentials to continue."
        >
            <form className="space-y-5" onSubmit={handleSubmit}>
                <div className="space-y-2">
                    <label
                        htmlFor="username"
                        className="text-sm font-medium"
                    >
                        Username
                    </label>
                    <Input
                        id="username"
                        autoComplete="username"
                        value={username}
                        onChange={(event) => setUsername(event.target.value)}
                        disabled={isSubmitting}
                    />
                </div>

                <div className="space-y-2">
                    <label
                        htmlFor="password"
                        className="text-sm font-medium"
                    >
                        Password
                    </label>
                    <Input
                        id="password"
                        type="password"
                        autoComplete="current-password"
                        value={password}
                        onChange={(event) => setPassword(event.target.value)}
                        disabled={isSubmitting}
                    />
                </div>

                <Button
                    type="submit"
                    className="w-full"
                    disabled={isSubmitting}
                >
                    {isSubmitting ? "Logging in..." : "Log in"}
                </Button>
            </form>

            <p className="mt-6 text-center text-sm text-muted-foreground">
                No account?{" "}
                <Link
                    to="/register"
                    className="font-medium text-foreground underline-offset-4 hover:underline"
                >
                    Create one
                </Link>
            </p>
        </AuthPageLayout>
    );
}