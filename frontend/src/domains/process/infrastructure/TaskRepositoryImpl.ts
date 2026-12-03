// domains/task/infrastructure/TaskRepositoryImpl.ts
import axios from 'axios';

import { TaskAggregate } from '../../task/aggregate/TaskAggregate';
import { TaskResource } from '../../task/aggregate/TaskResource';
import { Cost } from '../../task/valueObjects/Cost';
import { Distribution } from '../../task/valueObjects/Distribution';
import type { ITaskRepository } from '../repositories/ITaskRepository';

export class TaskRepositoryImpl implements ITaskRepository {
    private apiUrl = 'http://localhost:8080/api/tasks';

    async save(task: TaskAggregate): Promise<void> {
        const dto = {
            id: task.id,
            name: task.name,
            distributionType: task.distribution.type,
            meanValue: task.distribution.meanValue,
            deviation: task.distribution.deviation,
            minValue: task.distribution.minValue,
            maxValue: task.distribution.maxValue,
            modeValue: task.distribution.modeValue,
            fixedCost: task.cost.fixedCost,
            resources: task.getResources().map(r => ({
                resourceId: r.getResourceId(),
                units: r.getUnits(),
                timetable: r.getTimetable()
            }))
        };

        await axios.post(this.apiUrl, dto);
    }

    async findById(id: string): Promise<TaskAggregate | null> {
        try {
            const response = await axios.get(`${this.apiUrl}/${id}`);
            const data = response.data;

            const distribution = new Distribution(
                data.distributionType,
                data.meanValue,
                data.deviation,
                data.minValue,
                data.maxValue,
                data.modeValue
            );

            const cost = new Cost(data.fixedCost);

            const resources = (data.resources || []).map((r: any) =>
                TaskResource.create(r.resourceId, r.units, r.timetable)
            );

            return new TaskAggregate(data.id, data.name, distribution, cost, resources);
        } catch (error) {
            return null;
        }
    }

    async findAll(): Promise<TaskAggregate[]> {
        const response = await axios.get(this.apiUrl);
        return response.data.map((data: any) => {
            const distribution = new Distribution(
                data.distributionType,
                data.meanValue,
                data.deviation,
                data.minValue,
                data.maxValue,
                data.modeValue
            );

            const cost = new Cost(data.fixedCost);

            const resources = (data.resources || []).map((r: any) =>
                TaskResource.create(r.resourceId, r.units, r.timetable)
            );

            return new TaskAggregate(data.id, data.name, distribution, cost, resources);
        });
    }

    async delete(id: string): Promise<void> {
        await axios.delete(`${this.apiUrl}/${id}`);
    }
}
