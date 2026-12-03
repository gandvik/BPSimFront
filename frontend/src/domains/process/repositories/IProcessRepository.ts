// domains/process/repositories/IProcessRepository.ts
import { BpmnElement } from '../types/BpmnElement';
import { UploadResponse } from '../types/UploadResponse';

export interface IProcessRepository {
    uploadFile(file: File): Promise<UploadResponse>;
    getElements(processId: string): Promise<BpmnElement[]>;
    saveElement(element: BpmnElement): Promise<void>;
}
