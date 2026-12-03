import { BpmnElement } from './BpmnElement';

export class UploadResponse {
    constructor(
        public readonly fileName: string,
        public readonly message: string,
        public readonly elements: readonly BpmnElement[]
    ) {
        if (!fileName.trim()) {
            throw new Error('UploadResponse fileName cannot be empty');
        }
    }

    getElementCount(): number {
        return this.elements.length;
    }

    hasElements(): boolean {
        return this.elements.length > 0;
    }

    getTasks(): readonly BpmnElement[] {
        return this.elements.filter(el => el.isTask());
    }

    getGateways(): readonly BpmnElement[] {
        return this.elements.filter(el => el.isGateway());
    }

    getEvents(): readonly BpmnElement[] {
        return this.elements.filter(el => el.isEvent());
    }

    getCalendars(): readonly BpmnElement[] {
        return this.elements.filter(el => el.isCalendar());
    }

    getResources(): readonly BpmnElement[] {
        return this.elements.filter(el => el.isResource());
    }

    getElementsByType(type: string): readonly BpmnElement[] {
        return this.elements.filter(el => el.type === type);
    }

    toJSON() {
        return {
            fileName: this.fileName,
            message: this.message,
            elements: this.elements.map(el => el.toJSON()),
            elementCount: this.getElementCount(),
        };
    }

    static create(fileName: string, message: string, elements: readonly BpmnElement[]): UploadResponse {
        return new UploadResponse(fileName, message, elements);
    }
}
