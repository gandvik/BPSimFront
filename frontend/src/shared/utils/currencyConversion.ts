import type { Currency } from '@/shared/types/common';

const RUB_PER_CURRENCY_UNIT: Record<Currency, number> = {
    RUB: 1,
    USD: 78,
    EUR: 90,
    GBP: 105,
    CHF: 94,
    JPY: 0.54,
    CNY: 10.8,
};

const roundMoney = (value: number): number => Math.round(value * 100) / 100;

export const convertCurrencyAmount = (
    value: number | undefined | null | '',
    fromCurrency: Currency,
    toCurrency: Currency,
): number | undefined | '' => {
    if (value === '' || value === undefined || value === null || Number.isNaN(Number(value))) {
        return value === '' ? '' : undefined;
    }

    if (fromCurrency === toCurrency) {
        return roundMoney(Number(value));
    }

    const fromRate = RUB_PER_CURRENCY_UNIT[fromCurrency];
    const toRate = RUB_PER_CURRENCY_UNIT[toCurrency];

    if (!fromRate || !toRate) {
        return roundMoney(Number(value));
    }

    const valueInRub = Number(value) * fromRate;
    return roundMoney(valueInRub / toRate);
};

export const normalizeCurrencyCode = (value?: string | null): Currency => {
    const normalized = value?.trim().toUpperCase();
    if (normalized && normalized in RUB_PER_CURRENCY_UNIT) {
        return normalized as Currency;
    }
    return 'USD';
};
