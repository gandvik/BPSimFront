import type { CalendarFormValues } from '@/domains/calendar/types/calendar';
import type { ResourceFormValues } from '@/domains/resource/types/resource';
import type { TaskFormValues } from '@/domains/task/types/task';

export interface ElementIdentity {
    id: string;
    name: string;
    type: string;
}

const TASK_TYPE = 'TASK';

const findFirstByLocalName = (root: Element | Document | null | undefined, localName: string): Element | null => {
    if (!root) return null;
    const nodes = root.getElementsByTagNameNS('*', localName);
    return nodes.length > 0 ? nodes[0] as Element : null;
};

const dayToShortKey = (day?: string | null): string | null => {
    const normalized = day?.trim().toUpperCase();
    switch (normalized) {
        case 'MON':
        case 'MONDAY':
            return 'MON';
        case 'TUE':
        case 'TUESDAY':
            return 'TUE';
        case 'WED':
        case 'WEDNESDAY':
            return 'WED';
        case 'THU':
        case 'THURSDAY':
            return 'THU';
        case 'FRI':
        case 'FRIDAY':
            return 'FRI';
        case 'SAT':
        case 'SATURDAY':
            return 'SAT';
        case 'SUN':
        case 'SUNDAY':
            return 'SUN';
        default:
            return null;
    }
};

const parseIsoStartingHour = (value?: string | null): number | null => {
    if (!value) return null;
    const match = value.match(/T(\d+)H(?:(\d+)M)?/i);
    if (!match) return null;
    return Number.parseInt(match[1], 10);
};

const parseIsoDurationHours = (value?: string | null): number | null => {
    if (!value) return null;
    const match = value.match(/PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?/i);
    if (!match) return null;
    const hours = Number.parseInt(match[1] ?? '0', 10);
    const minutes = Number.parseInt(match[2] ?? '0', 10);
    return hours + (minutes > 0 ? 1 : 0);
};

const toSupportedDistribution = (
    distributionType: TaskFormValues['distributionType'],
    meanValue?: number,
    deviation?: number,
): Pick<TaskFormValues, 'distributionType' | 'meanValue' | 'deviation'> => ({
    distributionType,
    meanValue,
    deviation,
});

const parseDistributionFromDuration = (durationElement: Element | null): Pick<TaskFormValues,
    'distributionType' | 'meanValue' | 'deviation' | 'minValue' | 'maxValue' | 'modeValue' | 'userDistributionPoints'
> => {
    if (!durationElement) {
        return { distributionType: 'Constant' };
    }

    const fixedValue = findFirstByLocalName(durationElement, 'FixedValue')?.textContent;
    if (fixedValue) {
        return {
            distributionType: 'Constant',
            meanValue: Number(fixedValue),
        };
    }

    const normal = findFirstByLocalName(durationElement, 'NormalDistribution');
    if (normal) {
        return toSupportedDistribution(
            'Normal',
            Number(normal.getAttribute('mean') || 0),
            Number(normal.getAttribute('standardDeviation') || normal.getAttribute('arg1') || 0),
        );
    }

    const exponential = findFirstByLocalName(durationElement, 'ExponentialDistribution');
    if (exponential) {
        const mean = Number(exponential.getAttribute('mean') || 0);
        const arg1 = Number(exponential.getAttribute('arg1') || 0);
        return toSupportedDistribution('Exponential', mean > 0 ? mean : arg1);
    }

    return { distributionType: 'Constant' };
};

const parseXmlDocument = (xml: string | null): Document | null => {
    if (!xml) return null;
    const document = new DOMParser().parseFromString(xml, 'application/xml');
    return document.getElementsByTagName('parsererror').length > 0 ? null : document;
};

export const extractTaskValuesFromXml = (
    xml: string | null,
    elements: readonly ElementIdentity[] = [],
): Map<string, TaskFormValues> => {
    const tasks = new Map<string, TaskFormValues>();
    const document = parseXmlDocument(xml);
    if (!document) return tasks;

    const taskNames = new Map(
        elements
            .filter((element) => element.type === TASK_TYPE)
            .map((element) => [element.id, element.name || element.id]),
    );

    const parameterNodes = [
        ...Array.from(document.getElementsByTagNameNS('*', 'ElementParameters')),
        ...Array.from(document.getElementsByTagNameNS('*', 'ElementParameter')),
    ] as Element[];

    parameterNodes.forEach((node) => {
        const elementId = node.getAttribute('elementRef');
        if (!elementId || !taskNames.has(elementId)) return;

        const duration = findFirstByLocalName(findFirstByLocalName(node, 'TimeParameters'), 'Duration');
        const distribution = parseDistributionFromDuration(duration);
        const fixedCostText = findFirstByLocalName(findFirstByLocalName(node, 'FixedCost'), 'FixedValue')?.textContent;
        const assignmentValue =
            findFirstByLocalName(findFirstByLocalName(findFirstByLocalName(node, 'ResourceAssignmentExpression'), 'Expression'), 'StringValue')?.textContent
            ?? findFirstByLocalName(findFirstByLocalName(findFirstByLocalName(findFirstByLocalName(node, 'ResourceParameters'), 'ResourceAssignmentExpression'), 'Expression'), 'StringValue')?.textContent;

        const resources = assignmentValue
            ? assignmentValue
                .split(',')
                .map((resourceId) => resourceId.trim())
                .filter(Boolean)
                .map((resourceId) => ({ resourceId, units: 1, timetable: '' }))
            : [];

        tasks.set(elementId, {
            id: elementId,
            name: taskNames.get(elementId) || elementId,
            resources,
            fixedCost: fixedCostText !== undefined && fixedCostText !== null && fixedCostText !== ''
                ? Number(fixedCostText)
                : undefined,
            costCurrency: 'EUR',
            distributionType: distribution.distributionType,
            meanValue: distribution.meanValue,
            deviation: distribution.deviation,
            minValue: distribution.minValue,
            maxValue: distribution.maxValue,
            modeValue: distribution.modeValue,
            userDistributionPoints: distribution.userDistributionPoints,
            costThreshold: undefined,
            costThresholdCurrency: 'EUR',
            costPerHour: undefined,
            durationThreshold: undefined,
            durationThresholdUnit: 'MIN',
        });
    });

    return tasks;
};

export const extractResourceValuesFromXml = (xml: string | null): Map<string, ResourceFormValues> => {
    const resources = new Map<string, ResourceFormValues>();
    const document = parseXmlDocument(xml);
    if (!document) return resources;

    const resourceNodes = [
        ...Array.from(document.getElementsByTagNameNS('*', 'ResourceParameters')),
        ...Array.from(document.getElementsByTagNameNS('*', 'ResourceParameter')),
    ] as Element[];

    resourceNodes.forEach((node) => {
        const elementId =
            node.getAttribute('resourceId')
            || findFirstByLocalName(node, 'ResourceId')?.textContent?.trim()
            || node.getAttribute('id');
        if (!elementId) return;

        const name =
            node.getAttribute('name')
            || findFirstByLocalName(node, 'ResourceName')?.textContent?.trim()
            || elementId;
        const quantityText =
            findFirstByLocalName(findFirstByLocalName(node, 'Quantity'), 'FixedValue')?.textContent
            || findFirstByLocalName(findFirstByLocalName(node, 'Amount'), 'FixedValue')?.textContent;
        const costText = findFirstByLocalName(findFirstByLocalName(node, 'CostPerHour'), 'FixedValue')?.textContent;
        const workingCalendar = findFirstByLocalName(node, 'CalendarRef')?.textContent?.trim() || '';
        const description = Array.from(node.getElementsByTagNameNS('*', 'VendorExtension'))
            .find((extension) => extension.getAttribute('name') === 'description')
            ?.textContent?.trim() || '';

        resources.set(elementId, {
            elementId,
            name,
            description,
            quantity: quantityText ? Number(quantityText) : 1,
            costPerHour: costText ? Number(costText) : undefined,
            workingCalendar,
        });
    });

    return resources;
};

export const extractCalendarValuesFromXml = (xml: string | null): Map<string, CalendarFormValues> => {
    const calendars = new Map<string, CalendarFormValues>();
    const document = parseXmlDocument(xml);
    if (!document) return calendars;

    const calendarNodes = [
        ...Array.from(document.getElementsByTagNameNS('*', 'CalendarParameters')),
        ...Array.from(document.getElementsByTagNameNS('*', 'CalendarParameter')),
    ] as Element[];

    calendarNodes.forEach((node) => {
        if (!node.hasAttribute('calendarId')) return;

        const id = node.getAttribute('calendarId');
        const name = node.getAttribute('name') || id;
        const workingHours: Record<string, number[]> = {
            MON: [],
            TUE: [],
            WED: [],
            THU: [],
            FRI: [],
            SAT: [],
            SUN: [],
        };

        Array.from(node.getElementsByTagNameNS('*', 'TimeSegment')).forEach((segment) => {
            const weekDay = dayToShortKey(findFirstByLocalName(segment, 'WeekDay')?.textContent);
            const startHour = parseIsoStartingHour(findFirstByLocalName(segment, 'StartingTime')?.textContent);
            const durationHours = parseIsoDurationHours(findFirstByLocalName(segment, 'Duration')?.textContent);
            if (!weekDay || startHour === null || durationHours === null) return;

            const hours = Array.from({ length: durationHours }, (_, index) => startHour + index).filter((hour) => hour >= 0 && hour <= 23);
            workingHours[weekDay] = Array.from(new Set([...(workingHours[weekDay] || []), ...hours])).sort((a, b) => a - b);
        });

        const exceptions = Array.from(node.getElementsByTagNameNS('*', 'VendorExtension'))
            .find((extension) => extension.getAttribute('name') === 'holidays')
            ?.getElementsByTagName('holiday');

        const parsedExceptions = exceptions
            ? Array.from(exceptions).map((holiday) => {
                const isoDate = holiday.getAttribute('date') || '';
                const type = holiday.getAttribute('type') || 'FULL_DAY_OFF';
                const hours = holiday.getAttribute('hours');
                const [year, month, day] = isoDate.split('-');
                return {
                    date: year && month && day ? `${day}.${month}.${year}` : isoDate,
                    exceptionType: type as 'FULL_DAY_OFF' | 'SHORTENED_DAY',
                    hours: hours ? Number(hours) : undefined,
                };
            })
            : [];

        calendars.set(id, {
            id,
            elementId: id,
            name,
            isDefault: id === 'DEFAULT_TIMETABLE',
            workingHours,
            exceptions: parsedExceptions,
        });
    });

    return calendars;
};
