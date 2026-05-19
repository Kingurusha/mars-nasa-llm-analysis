import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ApiError } from "@/shared/api/client";
import { useAuth } from "@/features/auth/hooks";
import { AuthPageLayout } from "./AuthPageLayout";

export function RegisterPage() {
    const navigate = useNavigate();
    const { register } = useAuth();

    const [username, setUsername] = useState("");
    const [password, setPassword] = useState("");
    const [isSubmitting, setIsSubmitting] = useState(false);

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();

        const trimmedUsername = username.trim();

        if (!trimmedUsername || !password) {
            toast.error("Enter username and password");
            return;
        }

        setIsSubmitting(true);

        try {
            await register({
                username: trimmedUsername,
                password,
            });

            toast.success("Account created");
            navigate("/search", { replace: true });
        } catch (error) {
            const message =
                error instanceof ApiError
                    ? error.message
                    : "Registration failed";

            toast.error(message);
        } finally {
            setIsSubmitting(false);
        }
    }

    return (
        <AuthPageLayout
            title="Create account"
            description="Register a new account to use the catalog."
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
                        autoComplete="new-password"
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
                    {isSubmitting ? "Creating account..." : "Create account"}
                </Button>
            </form>

            <p className="mt-6 text-center text-sm text-muted-foreground">
                Already have an account?{" "}
                <Link
                    to="/login"
                    className="font-medium text-foreground underline-offset-4 hover:underline"
                >
                    Log in
                </Link>
            </p>
        </AuthPageLayout>
    );
}