export const formatFileSize = (bytes: number): string => {
    if (bytes === 0) return '0 Bytes';
    const k = 1024;
    const sizes = ['Bytes', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return `${(bytes / Math.pow(k, i)).toFixed(2)} ${sizes[i]}`;
};

export const getFileExtension = (fileName: string): string => {
    const lastDotIndex = fileName.lastIndexOf('.');
    return lastDotIndex === -1 ? '' : fileName.slice(lastDotIndex + 1);
};

export const validateFileExtension = (fileName: string, allowedExtensions: readonly string[]): boolean => {
    const lowerFileName = fileName.toLowerCase();
    return allowedExtensions.some(ext => lowerFileName.endsWith(ext));
};
