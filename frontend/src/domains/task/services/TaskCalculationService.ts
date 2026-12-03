import { TaskAggregate } from '@/domains/task';

export class TaskCalculationService {
    static calculateExpectedDuration(task: TaskAggregate): number {
        const distribution = task.distribution;

        switch (distribution.type) {
            case 'Constant':
                return distribution.meanValue ?? 0;
            case 'Normal':
                return distribution.meanValue ?? 0;
            case 'Exponential':
                return distribution.meanValue ?? 0;
            default:
                return 0;
        }
    }

    static calculateTotalCost(task: TaskAggregate): number {
        const baseCost = task.cost.getTotalCost();
        const resourceCount = task.getResourceCount();
        return baseCost * resourceCount;
    }
}
