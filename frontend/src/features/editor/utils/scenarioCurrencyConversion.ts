import type { ResourceFormValues } from '@/domains/resource/types/resource';
import type { TaskFormValues } from '@/domains/task/types/task';
import type { Currency } from '@/shared/types/common';
import { convertCurrencyAmount } from '@/shared/utils/currencyConversion';

export const convertTaskCostsForCurrency = (
    values: TaskFormValues,
    fromCurrency: Currency,
    toCurrency: Currency,
): TaskFormValues => ({
    ...values,
    fixedCost: convertCurrencyAmount(values.fixedCost, fromCurrency, toCurrency),
    costThreshold: convertCurrencyAmount(values.costThreshold, fromCurrency, toCurrency),
    costPerHour: convertCurrencyAmount(values.costPerHour, fromCurrency, toCurrency),
    costCurrency: toCurrency,
    costThresholdCurrency: toCurrency,
});

export const convertResourceCostsForCurrency = (
    values: ResourceFormValues,
    fromCurrency: Currency,
    toCurrency: Currency,
): ResourceFormValues => ({
    ...values,
    costPerHour: convertCurrencyAmount(values.costPerHour, fromCurrency, toCurrency),
});

export const convertStoredScenarioCosts = (
    tasks: Map<string, TaskFormValues>,
    resources: Map<string, ResourceFormValues>,
    fromCurrency: Currency,
    toCurrency: Currency,
) => {
    if (fromCurrency === toCurrency) {
        return {
            tasks: new Map(tasks),
            resources: new Map(resources),
        };
    }

    return {
        tasks: new Map(
            Array.from(tasks.entries()).map(([elementId, taskValues]) => [
                elementId,
                convertTaskCostsForCurrency(taskValues, fromCurrency, toCurrency),
            ]),
        ),
        resources: new Map(
            Array.from(resources.entries()).map(([elementId, resourceValues]) => [
                elementId,
                convertResourceCostsForCurrency(resourceValues, fromCurrency, toCurrency),
            ]),
        ),
    };
};
