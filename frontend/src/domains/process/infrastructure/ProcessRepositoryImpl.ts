import axios, { AxiosError } from 'axios';

import { API_ENDPOINTS } from '../../../shared/config/api';
import type { IProcessRepository } from '../repositories/IProcessRepository';
import { BpmnElement } from '../types/BpmnElement';
import { UploadResponse } from '../types/UploadResponse';

export class ProcessRepositoryImpl implements IProcessRepository {
    async uploadFile(file: File): Promise<UploadResponse> {
        try {
            const formData = new FormData();
            formData.append('file', file);

            const response = await axios.post<UploadResponse>(API_ENDPOINTS.UPLOAD, formData, {
                headers: { 'Content-Type': 'multipart/form-data' },
            });

            return response.data;
        } catch (error) {
            if (error instanceof AxiosError) {
                throw new Error(`Upload failed: ${error.response?.data?.message || error.message}`);
            }
            throw error;
        }
    }

    async getElements(processId: string): Promise<BpmnElement[]> {
        try {
            const response = await axios.get<BpmnElement[]>(API_ENDPOINTS.GET_SCENARIO_CONFIG(processId));
            return response.data;
        } catch (error) {
            if (error instanceof AxiosError) {
                throw new Error(`Failed to fetch elements: ${error.response?.data?.message || error.message}`);
            }
            throw error;
        }
    }

    async saveElement(element: BpmnElement): Promise<void> {
        try {
            await axios.post(API_ENDPOINTS.SAVE_FROM_FRONTEND, element);
        } catch (error) {
            if (error instanceof AxiosError) {
                throw new Error(`Failed to save element: ${error.response?.data?.message || error.message}`);
            }
            throw error;
        }
    }
}
