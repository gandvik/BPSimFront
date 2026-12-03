import axios from 'axios';

import { API_BASE_URL, API_CONFIG } from './api';

export const apiClient = axios.create({
    baseURL: API_BASE_URL,
    timeout: API_CONFIG.TIMEOUT,
    headers: {
        'Content-Type': 'application/json',
    },
});

apiClient.interceptors.response.use(
    (response) => response,
    (error) => {
        const message = error instanceof Error ? error.message : 'Unknown error';
        console.error('API Error:', message);
        return Promise.reject(error instanceof Error ? error : new Error(message));
    }
);

