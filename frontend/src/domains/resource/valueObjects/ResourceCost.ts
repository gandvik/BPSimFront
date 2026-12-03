export class ResourceCost {
    constructor(
        public readonly costPerHour: number,
        public readonly currency = 'RUB'
    ) {
        if (costPerHour < 0) {
            throw new Error('Cost per hour cannot be negative');
        }
    }

    calculateTotalCost(hours: number): number {
        return this.costPerHour * hours;
    }

    withCostPerHour(costPerHour: number): ResourceCost {
        return new ResourceCost(costPerHour, this.currency);
    }

    toJSON() {
        return {
            costPerHour: this.costPerHour,
            currency: this.currency,
        };
    }

    static zero(): ResourceCost {
        return new ResourceCost(0);
    }

    static fromValue(costPerHour: number): ResourceCost {
        return new ResourceCost(costPerHour);
    }
}