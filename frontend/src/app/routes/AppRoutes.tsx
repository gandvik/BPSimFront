import { Routes, Route } from 'react-router-dom';

import { ROUTES } from './routeConfig';

import { EditorPage } from '@/pages';

interface AppRoutesProps {
    children?: React.ReactNode;
}

export const AppRoutes = ({ children }: AppRoutesProps) => {
    return (
        <Routes>
            <Route path={ROUTES.HOME} element={<EditorPage />} />
            <Route path={ROUTES.EDITOR} element={<EditorPage />} />
            {children}
        </Routes>
    );
};
