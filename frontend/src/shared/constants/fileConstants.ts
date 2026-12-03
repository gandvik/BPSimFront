export const SUPPORTED_FILE_TYPES = ['.xml', '.bpmn'] as const;

export const ACCEPTED_FILE_EXTENSIONS = '.xml,.bpmn' as const;

export const UPLOAD_TEXTS = {
    title: 'BPSIM редактор',
    dragHint: 'Перетащите файл сюда',
    buttonLabel: 'Выбрать файл...',
    supportedFormats: `Поддерживаемые форматы: ${SUPPORTED_FILE_TYPES.join(', ')}`,
} as const;

export const FILE_CONSTANTS = {
    MAX_SIZE_BYTES: 10 * 1024 * 1024, // 10 MB
    MAX_SIZE_MB: 10,
    ALLOWED_EXTENSIONS: SUPPORTED_FILE_TYPES,
    ENCODING: 'UTF-8',
} as const;

export const FILE_INFO_TEXTS = {
    sizeLabel: 'Размер:',
    typeLabel: 'Тип:',
    readyMessage: 'Файл готов к работе',
} as const;

export const FILE_STATUS_MESSAGES = {
    idle: 'Файл не загружен',
    loading: 'Загрузка...',
    saved: 'Файл успешно загружен',
    error: 'Ошибка загрузки',
} as const;
