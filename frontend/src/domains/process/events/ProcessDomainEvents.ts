// domains/process/events/ProcessDomainEvents.ts
import { BpmnElement } from '../types/BpmnElement';
import { UploadResponse } from '../types/UploadResponse';

export interface DomainEvent {
    readonly occurredOn: Date;
    readonly type: string;
}

export class FileUploadedEvent implements DomainEvent {
    public readonly occurredOn: Date = new Date();
    public readonly type = 'FileUploadedEvent';

    constructor(
        public readonly uploadResponse: UploadResponse
    ) {}
}

export class ElementValidatedEvent implements DomainEvent {
    public readonly occurredOn: Date = new Date();
    public readonly type = 'ElementValidatedEvent';

    constructor(
        public readonly elementId: string,
        public readonly isValid: boolean
    ) {}
}

export class ProcessModifiedEvent implements DomainEvent {
    public readonly occurredOn: Date = new Date();
    public readonly type = 'ProcessModifiedEvent';

    constructor(
        public readonly processId: string,
        public readonly changedElements: readonly BpmnElement[]
    ) {}
}
