import { createBrowserRouter, Navigate } from "react-router-dom";

import { ProtectedRoute } from "@/features/auth/components/ProtectedRoute";
import { PublicOnlyRoute } from "@/features/auth/components/PublicOnlyRoute";
import { LoginPage } from "@/features/auth/components/LoginPage";
import { RegisterPage } from "@/features/auth/components/RegisterPage";

import { AppLayout } from "@/shared/components/AppLayout";
import { AnalysisHistoryPage } from "@/pages/AnalysisHistoryPage";
import { CollectionDetailsPage } from "@/pages/CollectionDetailsPage";
import { CollectionsPage } from "@/pages/CollectionsPage";
import { CompareCollectionsPage } from "@/pages/CompareCollectionsPage";
import { ImageDetailsPage } from "@/pages/ImageDetailsPage";
import { NotFoundPage } from "@/pages/NotFoundPage";
import { SearchPage } from "@/pages/SearchPage";
import { HelpPage } from "@/pages/HelpPage";

export const router = createBrowserRouter([
    {
        element: <PublicOnlyRoute />,
        children: [
            {
                path: "/login",
                element: <LoginPage />,
            },
            {
                path: "/register",
                element: <RegisterPage />,
            },
        ],
    },
    {
        element: <ProtectedRoute />,
        children: [
            {
                path: "/",
                element: <AppLayout />,
                children: [
                    {
                        index: true,
                        element: <Navigate to="/search" replace />,
                    },
                    {
                        path: "search",
                        element: <SearchPage />,
                    },
                    {
                        path: "images/:imageId",
                        element: <ImageDetailsPage />,
                    },
                    {
                        path: "collections",
                        element: <CollectionsPage />,
                    },
                    {
                        path: "collections/:collectionId",
                        element: <CollectionDetailsPage />,
                    },
                    {
                        path: "compare",
                        element: <CompareCollectionsPage />,
                    },
                    {
                        path: "analysis",
                        element: <AnalysisHistoryPage />,
                    },
                    {
                        path: "help",
                        element: <HelpPage />,
                    },
                ],
            },
        ],
    },
    {
        path: "*",
        element: <NotFoundPage />,
    },
]);