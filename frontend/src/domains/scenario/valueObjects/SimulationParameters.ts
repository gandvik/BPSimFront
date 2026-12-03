export class SimulationParameters {
    constructor(
        public readonly warmUpTime: number,
        public readonly replicationLength: number,
        public readonly numberOfReplications: number,
        public readonly timeUnit = 'Minutes'
    ) {
        this.validate();
    }

    private validate(): void {
        if (this.warmUpTime < 0) {
            throw new Error('Warm-up time cannot be negative');
        }
        if (this.replicationLength <= 0) {
            throw new Error('Replication length must be positive');
        }
        if (this.numberOfReplications < 1) {
            throw new Error('Number of replications must be at least 1');
        }
    }

    getTotalSimulationTime(): number {
        return this.warmUpTime + this.replicationLength;
    }

    withWarmUpTime(warmUpTime: number): SimulationParameters {
        return new SimulationParameters(
            warmUpTime,
            this.replicationLength,
            this.numberOfReplications,
            this.timeUnit
        );
    }

    withReplicationLength(replicationLength: number): SimulationParameters {
        return new SimulationParameters(
            this.warmUpTime,
            replicationLength,
            this.numberOfReplications,
            this.timeUnit
        );
    }

    withNumberOfReplications(numberOfReplications: number): SimulationParameters {
        return new SimulationParameters(
            this.warmUpTime,
            this.replicationLength,
            numberOfReplications,
            this.timeUnit
        );
    }

    toJSON() {
        return {
            warmUpTime: this.warmUpTime,
            replicationLength: this.replicationLength,
            numberOfReplications: this.numberOfReplications,
            timeUnit: this.timeUnit,
            totalSimulationTime: this.getTotalSimulationTime(),
        };
    }

    static createDefault(): SimulationParameters {
        return new SimulationParameters(0, 480, 10, 'Minutes');
    }
}