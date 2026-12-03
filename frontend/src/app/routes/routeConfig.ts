export const ROUTES = {
    HOME: '/',
    EDITOR: '/editor',
} as const;

export type RoutePath = typeof ROUTES[keyof typeof ROUTES];

export interface RouteConfig {
    path: RoutePath;
    label: string;
    protected?: boolean;
}

export const routeConfigs: RouteConfig[] = [
    {
        path: ROUTES.HOME,
        label: 'Home',
        protected: false,
    },
    {
        path: ROUTES.EDITOR,
        label: 'Editor',
        protected: false,
    },
];
