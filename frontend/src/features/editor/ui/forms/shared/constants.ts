export const TASK_FORM_DEFAULTS = {
    name: '',
    resources: [],
    deviation: undefined,
    meanValue: undefined,
    distributionType: 'Constant',
    fixedCost: undefined,
    costCurrency: 'EUR',
    costThreshold: undefined,
    costThresholdCurrency: 'EUR',
    durationThreshold: undefined,
    durationThresholdUnit: 'MIN',
};

export const RESOURCE_FORM_DEFAULTS = {
    name: '',
    description: '',
    quantity: 1,
    costPerHour: undefined,
    workingCalendar: '',
};

export const CALENDAR_FORM_DEFAULTS = {
    name: '',
    workingHours: {},
    exceptions: [],
};

export const GATEWAY_FORM_DEFAULTS = {
    name: '',
    gatewayType: 'XOR',
    flows: [{ name: '', value: 0 }],
};

export const DISTRIBUTION_TYPES = [
    { value: 'Constant', label: 'Constant' },
    { value: 'Normal', label: 'Normal' },
    { value: 'Exponential', label: 'Exponential' },
];

export const FLOW_DISTRIBUTION_TYPES = [
    { value: 'Constant', label: 'Constant' },
    { value: 'Normal', label: 'Normal' },
    { value: 'Exponential', label: 'Exponential' },
];

export const GATEWAY_TYPES = [
    { value: 'XOR', label: 'XOR (Исключающее ИЛИ)' },
    { value: 'AND', label: 'AND (И)' },
    { value: 'OR', label: 'OR (ИЛИ)' },
];

export const CURRENCY_OPTIONS = [
    { value: 'EUR', label: 'EUR' },
    { value: 'USD', label: 'USD' },
    { value: 'RUB', label: 'RUB' },
];

export const DURATION_UNITS = [
    { value: 'MIN', label: 'MIN' },
    { value: 'HR', label: 'HR' },
    { value: 'SEC', label: 'SEC' },
];

export const TIME_UNITS = [
    { value: 'hours', label: 'Часы' },
    { value: 'minutes', label: 'Минуты' },
    { value: 'days', label: 'Дни' },
];

export const DAYS = [
    { code: 'Пн', label: 'Понедельник' },
    { code: 'Вт', label: 'Вторник' },
    { code: 'Ср', label: 'Среда' },
    { code: 'Чт', label: 'Четверг' },
    { code: 'Пт', label: 'Пятница' },
    { code: 'Сб', label: 'Суббота' },
    { code: 'Вс', label: 'Воскресенье' },
];

export const HOURS = Array.from({ length: 24 }, (_, i) => i);

export const EXCEPTION_TYPES = [
    { value: 'FULL_DAY_OFF', label: 'Полный выходной' },
    { value: 'SHORTENED_DAY', label: 'Сокращенный день' },
];
