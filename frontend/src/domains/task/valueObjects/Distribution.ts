export type DistributionType =
    | 'Constant'
    | 'Normal'
    | 'Exponential';

export class Distribution {
    constructor(
        public readonly type: DistributionType,
        public readonly meanValue: number | undefined,
        public readonly deviation: number | undefined,
        public readonly minValue: number | undefined,
        public readonly maxValue: number | undefined,
        public readonly modeValue: number | undefined
    ) {
        this.validate();
    }

    private validate(): void {
        if (this.type === 'Constant' && this.meanValue === undefined) {
            throw new Error('Constant distribution requires mean value');
        }

        if (this.type === 'Normal' && (this.meanValue === undefined || this.deviation === undefined)) {
            throw new Error('Normal distribution requires mean and deviation');
        }

        if (this.type === 'Exponential' && this.meanValue === undefined) {
            throw new Error('Exponential distribution requires mean value');
        }

        if (this.deviation !== undefined && this.deviation < 0) {
            throw new Error('Deviation cannot be negative');
        }
    }

    withType(type: DistributionType): Distribution {
        return new Distribution(type, this.meanValue, this.deviation, this.minValue, this.maxValue, this.modeValue);
    }

    withMeanValue(meanValue: number): Distribution {
        return new Distribution(this.type, meanValue, this.deviation, this.minValue, this.maxValue, this.modeValue);
    }

    withDeviation(deviation: number): Distribution {
        return new Distribution(this.type, this.meanValue, deviation, this.minValue, this.maxValue, this.modeValue);
    }

    toJSON() {
        return {
            type: this.type,
            meanValue: this.meanValue,
            deviation: this.deviation,
            minValue: this.minValue,
            maxValue: this.maxValue,
            modeValue: this.modeValue,
        };
    }

    static constant(meanValue: number): Distribution {
        return new Distribution('Constant', meanValue, undefined, undefined, undefined, undefined);
    }

    static normal(meanValue: number, deviation: number): Distribution {
        return new Distribution('Normal', meanValue, deviation, undefined, undefined, undefined);
    }

    static exponential(meanValue: number): Distribution {
        return new Distribution('Exponential', meanValue, undefined, undefined, undefined, undefined);
    }
}
