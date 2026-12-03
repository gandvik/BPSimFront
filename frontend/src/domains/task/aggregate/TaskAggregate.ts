import { Cost } from '../valueObjects/Cost';
import { Distribution } from '../valueObjects/Distribution';

import { TaskResource } from './TaskResource';

export class TaskAggregate {
    private resources = new Map<string, TaskResource>();

    constructor(
        public readonly id: string,
        public readonly name: string,
        public readonly distribution: Distribution,
        public readonly cost: Cost,
        resources: readonly TaskResource[] = []
    ) {
        resources.forEach(resource => {
            this.resources.set(resource.getResourceId(), resource);
        });
    }

    addResource(resource: TaskResource): TaskAggregate {
        if (this.resources.has(resource.getResourceId())) {
            throw new Error(`Resource ${resource.getResourceId()} already exists in task`);
        }

        const newResources = [...this.resources.values(), resource];
        return new TaskAggregate(this.id, this.name, this.distribution, this.cost, newResources);
    }

    removeResource(resourceId: string): TaskAggregate {
        if (!this.resources.has(resourceId)) {
            throw new Error(`Resource ${resourceId} not found in task`);
        }

        const newResources = [...this.resources.values()].filter(r => r.getResourceId() !== resourceId);
        return new TaskAggregate(this.id, this.name, this.distribution, this.cost, newResources);
    }

    updateResource(resourceId: string, units: number, timetable: string): TaskAggregate {
        const existingResource = this.resources.get(resourceId);
        if (!existingResource) {
            throw new Error(`Resource ${resourceId} not found in task`);
        }

        const updatedResource = existingResource.update(units, timetable);
        return this.removeResource(resourceId).addResource(updatedResource);
    }

    getResources(): readonly TaskResource[] {
        return [...this.resources.values()];
    }

    getResourceCount(): number {
        return this.resources.size;
    }

    getTotalResourceUnits(): number {
        return [...this.resources.values()].reduce((sum, r) => sum + r.getUnits(), 0);
    }

    withDistribution(distribution: Distribution): TaskAggregate {
        return new TaskAggregate(this.id, this.name, distribution, this.cost, [...this.resources.values()]);
    }

    withCost(cost: Cost): TaskAggregate {
        return new TaskAggregate(this.id, this.name, this.distribution, cost, [...this.resources.values()]);
    }

    withName(name: string): TaskAggregate {
        return new TaskAggregate(this.id, name, this.distribution, this.cost, [...this.resources.values()]);
    }

    static create(
        id: string,
        name: string,
        distribution: Distribution,
        cost: Cost = Cost.zero()
    ): TaskAggregate {
        return new TaskAggregate(id, name, distribution, cost, []);
    }
}
