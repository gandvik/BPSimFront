export type UploadStatus = 'idle' | 'loading' | 'saved' | 'error';

export const UploadStatusValues = {
    IDLE: 'idle' as UploadStatus,
    LOADING: 'loading' as UploadStatus,
    SAVED: 'saved' as UploadStatus,
    ERROR: 'error' as UploadStatus,
};
