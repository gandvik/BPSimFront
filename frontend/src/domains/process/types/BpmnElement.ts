import type { ProcessElementType } from './ProcessElement';

const VALID_PROCESS_TYPES: readonly ProcessElementType[] = ['TASK', 'GATEWAY', 'EVENT', 'CALENDAR', 'RESOURCE'] as const;

export class BpmnElement {
    constructor(
        public readonly id: string,
        public readonly name: string,
        public readonly type: string,
        public readonly processId: string,
        public readonly hasSimulationParams = false
    ) {
        if (!id.trim()) {
            throw new Error('BpmnElement id cannot be empty');
        }
        if (!processId.trim()) {
            throw new Error('BpmnElement processId cannot be empty');
        }
    }

    toProcessElementType(): ProcessElementType {
        const mappedType = this.type.toUpperCase() as ProcessElementType;
        return VALID_PROCESS_TYPES.includes(mappedType) ? mappedType : 'TASK';
    }

    isTask(): boolean {
        return this.type === 'TASK';
    }

    isGateway(): boolean {
        return this.type === 'GATEWAY';
    }

    isEvent(): boolean {
        return this.type === 'EVENT';
    }

    isCalendar(): boolean {
        return this.type === 'CALENDAR';
    }

    isResource(): boolean {
        return this.type === 'RESOURCE';
    }

    hasValidType(): boolean {
        return VALID_PROCESS_TYPES.includes(this.toProcessElementType());
    }

    toJSON() {
        return {
            id: this.id,
            name: this.name,
            type: this.type,
            processId: this.processId,
            hasSimulationParams: this.hasSimulationParams,
        };
    }

    static create(id: string, name: string, type: string, processId: string, hasSimulationParams = false): BpmnElement {
        return new BpmnElement(id, name, type, processId, hasSimulationParams);
    }
}
