// domains/process/application/UploadFileUseCase.ts
import { FileUploadedEvent } from '../events/ProcessDomainEvents';
import type { IProcessRepository } from '../repositories/IProcessRepository';
import { UploadResponse } from '../types/UploadResponse';

export class UploadFileUseCase {
    constructor(private readonly repository: IProcessRepository) {}

    async execute(file: File): Promise<{ response: UploadResponse; event: FileUploadedEvent }> {
        const response = await this.repository.uploadFile(file);
        const event = new FileUploadedEvent(response);

        return { response, event };
    }
}
