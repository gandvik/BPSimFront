export interface BaseFormValues {
    elementId?: string;
    name: string;
}

export interface ApiResponse<T> {
    data: T;
    message?: string;
    success: boolean;
}

export interface ApiError {
    message: string;
    code?: string;
    status?: number;
    response?: {
        status: number;
        data?: {
            message?: string;
        };
    };
    request?: unknown;
}

export type ThemeMode = 'light' | 'dark';

export type DistributionType =
    | 'Constant'
    | 'Normal'
    | 'Exponential';

export type TimeUnit = 'Seconds' | 'Minutes' | 'Hours' | 'Days';

export type Currency = 'USD' | 'EUR' | 'RUB' | 'GBP' | 'CHF' | 'JPY' | 'CNY';

export type StatusType = 'idle' | 'loading' | 'saved' | 'running' | 'error';
