export interface ProcessElement {
    id: string;
    name: string;
    type: 'TASK' | 'GATEWAY' | 'EVENT' | 'CALENDAR' | 'RESOURCE';
    valid?: boolean;
    modified?: boolean;
}

export interface BpmnElement {
    id: string;
    name: string;
    type: string;
    processId: string;
    hasSimulationParams?: boolean;
}

export interface UploadResponse {
    fileName: string;
    message: string;
    elements: BpmnElement[];
}

export type UploadStatus = 'idle' | 'loading' | 'saved' | 'error';
