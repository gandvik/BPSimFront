import { TaskAggregate } from '../aggregate/TaskAggregate';
import type { ITaskRepository } from '../repositories/ITaskRepository';
import { Cost } from '../valueObjects/Cost';
import { Distribution, type DistributionType } from '../valueObjects/Distribution';

export interface UpdateTaskCommand {
    id: string;
    name?: string;
    distributionType?: DistributionType;
    meanValue?: number;
    deviation?: number;
    minValue?: number;
    maxValue?: number;
    modeValue?: number;
    fixedCost?: number;
}

export class UpdateTaskUseCase {
    constructor(private readonly repository: ITaskRepository) {}

    async execute(command: UpdateTaskCommand): Promise<TaskAggregate> {
        const existingTask = await this.repository.findById(command.id);

        if (!existingTask) {
            throw new Error(`Task with id ${command.id} not found`);
        }

        let updatedTask = existingTask;

        if (command.name) {
            updatedTask = updatedTask.withName(command.name);
        }

        if (command.distributionType) {
            const newDistribution = new Distribution(
                command.distributionType,
                command.meanValue ?? existingTask.distribution.meanValue,
                command.deviation ?? existingTask.distribution.deviation,
                command.minValue ?? existingTask.distribution.minValue,
                command.maxValue ?? existingTask.distribution.maxValue,
                command.modeValue ?? existingTask.distribution.modeValue
            );
            updatedTask = updatedTask.withDistribution(newDistribution);
        }

        if (command.fixedCost !== undefined) {
            const newCost = new Cost(command.fixedCost);
            updatedTask = updatedTask.withCost(newCost);
        }

        await this.repository.save(updatedTask);

        return updatedTask;
    }
}
