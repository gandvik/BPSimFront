import { BrowserRouter } from 'react-router-dom';

import { ThemeProvider, QueryProvider } from './providers';
import { AppRoutes } from './routes/AppRoutes';

function App() {
    return (
        <BrowserRouter>
            <QueryProvider>
                <ThemeProvider>
                    <AppRoutes />
                </ThemeProvider>
            </QueryProvider>
        </BrowserRouter>
    );
}

export default App;