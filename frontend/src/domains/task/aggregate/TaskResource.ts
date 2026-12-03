export class TaskResource {
    constructor(
        private readonly resourceId: string,
        private readonly units: number,
        private readonly timetable: string
    ) {
        if (units < 1) {
            throw new Error('Resource units must be at least 1');
        }
    }

    getResourceId(): string {
        return this.resourceId;
    }

    getUnits(): number {
        return this.units;
    }

    getTimetable(): string {
        return this.timetable;
    }

    update(units: number, timetable: string): TaskResource {
        return new TaskResource(this.resourceId, units, timetable);
    }

    withUnits(units: number): TaskResource {
        return new TaskResource(this.resourceId, units, this.timetable);
    }

    withTimetable(timetable: string): TaskResource {
        return new TaskResource(this.resourceId, this.units, timetable);
    }

    static create(resourceId: string, units: number, timetable: string): TaskResource {
        return new TaskResource(resourceId, units, timetable);
    }
}
