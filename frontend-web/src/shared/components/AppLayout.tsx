import { Link, NavLink, Outlet, useNavigate } from "react-router-dom";
import {
    CircleHelp,
    GitCompare,
    Library,
    LogOut,
    Search,
    Sparkles,
    UserCircle,
} from "lucide-react";

import { ScrollToTop } from "@/app/ScrollToTop";
import { Button } from "@/components/ui/button";
import { useAuth } from "@/features/auth/hooks";
import { cn } from "@/shared/lib/cn";

const navigationItems = [
    {
        label: "Search",
        path: "/search",
        icon: Search,
    },
    {
        label: "Collections",
        path: "/collections",
        icon: Library,
    },
    {
        label: "Compare",
        path: "/compare",
        icon: GitCompare,
    },
    {
        label: "Analysis",
        path: "/analysis",
        icon: Sparkles,
    },
    {
        label: "Help",
        path: "/help",
        icon: CircleHelp,
    },
];

export function AppLayout() {
    const navigate = useNavigate();
    const { user, logout } = useAuth();

    function handleLogout() {
        logout();
        navigate("/login", { replace: true });
    }

    return (
        <div className="min-h-screen bg-background text-foreground">
            <ScrollToTop />

            <header className="border-b bg-background">
                <div className="mx-auto flex min-h-16 w-full max-w-[1680px] items-center justify-between gap-4 px-4 py-3 sm:px-6">
                    <Link to="/search" className="flex shrink-0 items-center gap-3">
                        <img
                            src="/logo.png"
                            alt="Planetary Image Catalog logo"
                            className="h-12 w-12 object-contain"
                        />

                        <div className="hidden sm:block">
                            <p className="text-sm font-semibold leading-none">
                                Planetary Image Catalog
                            </p>
                            <p className="mt-1 text-xs text-muted-foreground">
                                Semantic search and image analysis
                            </p>
                        </div>
                    </Link>

                    <nav className="flex min-w-0 flex-1 items-center justify-center gap-1">
                        {navigationItems.map((item) => {
                            const Icon = item.icon;

                            return (
                                <NavLink
                                    key={item.path}
                                    to={item.path}
                                    className={({ isActive }) =>
                                        cn(
                                            "flex shrink-0 items-center justify-center gap-2 rounded-lg px-3 py-2 text-sm font-medium text-muted-foreground transition-colors hover:bg-muted hover:text-foreground",
                                            isActive && "bg-muted text-foreground"
                                        )
                                    }
                                >
                                    <Icon className="size-4" />
                                    <span>{item.label}</span>
                                </NavLink>
                            );
                        })}
                    </nav>

                    <div className="flex shrink-0 items-center gap-2 rounded-lg border px-3 py-2">
                        <div className="flex max-w-36 min-w-0 items-center gap-2 text-sm">
                            <UserCircle className="size-4 shrink-0 text-muted-foreground" />
                            <span className="truncate font-medium">
                                {user?.username}
                            </span>
                        </div>

                        <Button
                            type="button"
                            variant="ghost"
                            size="sm"
                            onClick={handleLogout}
                        >
                            <LogOut className="size-4" />
                            <span className="hidden xl:inline">Logout</span>
                        </Button>
                    </div>
                </div>
            </header>

            <main className="mx-auto w-full max-w-[1680px] px-4 py-8 sm:px-6">
                <Outlet />
            </main>
        </div>
    );
}