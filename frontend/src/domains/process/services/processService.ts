import { UploadFileUseCase } from '../application/UploadFileUseCase';
import { ProcessRepositoryImpl } from '../infrastructure/ProcessRepositoryImpl';
import type { UploadResponse } from '../types/UploadResponse';

const repository = new ProcessRepositoryImpl();
const uploadFileUseCase = new UploadFileUseCase(repository);

export const uploadBpmnFile = async (file: File): Promise<UploadResponse> => {
    const result = await uploadFileUseCase.execute(file);
    return result.response;
};
