import { TaskAggregate } from '../../task/aggregate/TaskAggregate';
import { Cost } from '../../task/valueObjects/Cost';
import { Distribution } from '../../task/valueObjects/Distribution';
import type { ITaskRepository } from '../repositories/ITaskRepository';

export interface CreateTaskCommand {
    id: string;
    name: string;
    distributionType: string;
    meanValue?: number;
    deviation?: number;
    minValue?: number;
    maxValue?: number;
    modeValue?: number;
    fixedCost?: number;
}

export class CreateTaskUseCase {
    constructor(private readonly repository: ITaskRepository) {}

    async execute(command: CreateTaskCommand): Promise<TaskAggregate> {
        const distribution = new Distribution(
            command.distributionType as any,
            command.meanValue,
            command.deviation,
            command.minValue,
            command.maxValue,
            command.modeValue
        );

        const cost = new Cost(command.fixedCost ?? 0);

        const task = TaskAggregate.create(command.id, command.name, distribution, cost);

        await this.repository.save(task);

        return task;
    }
}
