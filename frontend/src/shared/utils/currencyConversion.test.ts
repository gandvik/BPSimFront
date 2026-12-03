import { describe, expect, it } from 'vitest';

import { convertCurrencyAmount, normalizeCurrencyCode } from './currencyConversion';

describe('currencyConversion', () => {
    it('converts values through RUB instead of only changing a symbol', () => {
        expect(convertCurrencyAmount(10, 'EUR', 'RUB')).toBe(900);
        expect(convertCurrencyAmount(900, 'RUB', 'EUR')).toBe(10);
    });

    it('keeps amount unchanged when currency does not change', () => {
        expect(convertCurrencyAmount(12.345, 'USD', 'USD')).toBe(12.35);
    });

    it('keeps empty values empty', () => {
        expect(convertCurrencyAmount('', 'USD', 'RUB')).toBe('');
        expect(convertCurrencyAmount(undefined, 'USD', 'RUB')).toBeUndefined();
    });

    it('normalizes unsupported currency values to USD', () => {
        expect(normalizeCurrencyCode('eur')).toBe('EUR');
        expect(normalizeCurrencyCode('abc')).toBe('USD');
        expect(normalizeCurrencyCode(undefined)).toBe('USD');
    });
});
