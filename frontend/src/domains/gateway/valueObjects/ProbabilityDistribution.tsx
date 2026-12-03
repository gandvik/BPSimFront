export type DistributionType = 'Constant' | 'Normal';

export class ProbabilityDistribution {
    constructor(
        public readonly type: DistributionType,
        public readonly value: number,
        public readonly deviation?: number,
        public readonly min?: number,
        public readonly max?: number,
        public readonly mode?: number
    ) {
        this.validate();
    }

    private validate(): void {
        if (this.value < 0 || this.value > 1) {
            throw new Error('Probability must be between 0 and 1');
        }

        if (this.deviation !== undefined && this.deviation < 0) {
            throw new Error('Deviation cannot be negative');
        }

        if (this.min !== undefined && this.max !== undefined && this.min > this.max) {
            throw new Error('Min cannot be greater than max');
        }
    }

    isValid(): boolean {
        return this.value >= 0 && this.value <= 1;
    }

    withValue(value: number): ProbabilityDistribution {
        return new ProbabilityDistribution(
            this.type,
            value,
            this.deviation,
            this.min,
            this.max,
            this.mode
        );
    }

    withType(type: DistributionType): ProbabilityDistribution {
        return new ProbabilityDistribution(
            type,
            this.value,
            this.deviation,
            this.min,
            this.max,
            this.mode
        );
    }

    toJSON() {
        return {
            type: this.type,
            value: this.value,
            deviation: this.deviation,
            min: this.min,
            max: this.max,
            mode: this.mode,
        };
    }

    static constant(value: number): ProbabilityDistribution {
        return new ProbabilityDistribution('Constant', value);
    }

    static normal(value: number, deviation: number): ProbabilityDistribution {
        return new ProbabilityDistribution('Normal', value, deviation);
    }
}
