import type { ApiError } from '../types/common';

export const formatApiErrorMessage = (error: ApiError): string => {
    let message = 'Не удалось выполнить операцию. Проверьте соединение.';

    if (error.response) {
        message = error.response.data?.message ?? `Ошибка сервера: ${error.response.status.toString()}`;

        if (error.response.status === 413) {
            message = 'Размер файла превышает допустимый лимит (10 МБ).';
        }
    } else if (error.request) {
        message = 'Сервер не отвечает.';
    }

    return message;
};

export const getHttpStatusText = (status: number): string => {
    const statusTexts: Record<number, string> = {
        400: 'Неверный запрос',
        401: 'Не авторизован',
        403: 'Доступ запрещен',
        404: 'Не найдено',
        413: 'Слишком большой запрос',
        500: 'Внутренняя ошибка сервера',
        502: 'Неверный шлюз',
        503: 'Сервис недоступен',
    };
    return statusTexts[status] || `Ошибка ${status.toString()}`;
};
