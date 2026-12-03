import type { DistributionType } from '../valueObjects/Distribution';

export interface TaskResource {
    resourceId: string;
    units: number;
    timetable: string;
}

export interface TaskFormValues {
    id?: string;
    name: string;
    distributionType: DistributionType;
    meanValue?: number;
    deviation?: number;
    minValue?: number;
    maxValue?: number;
    modeValue?: number;
    resources: TaskResource[];
    selectedResourceId?: string;
    fixedCost?: number | '';
    costCurrency?: string;
    costThreshold?: number;
    costThresholdCurrency?: string;
    costPerHour?: number;
    durationThreshold?: number;
    durationThresholdUnit?: string;
    userDistributionPoints?: Array<{ xValue: number; probability: number }>;
}
