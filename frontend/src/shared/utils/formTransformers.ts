export const transformFieldValue = (value: unknown, type?: 'text' | 'number' | 'datetime-local'): unknown => {
    if (value === undefined || value === null) {
        return '';
    }

    if (type === 'number') {
        return value === '' ? '' : String(value);
    }

    return String(value);
};
