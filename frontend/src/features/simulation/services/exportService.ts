import axios from 'axios';

import { API_ENDPOINTS } from '@/shared/config/api';

export interface ExportXmlResponse {
  content: string;
  filename: string;
}

export const exportCombinedXml = async (scenarioId: string, scenarioName?: string): Promise<ExportXmlResponse> => {
  try {
    const response = await axios.get<string>(API_ENDPOINTS.EXPORT_XML(scenarioId), {
      responseType: 'text',
    });

    const timestamp = new Date().toISOString().replace(/[:.]/g, '-').slice(0, -5);
    const safeName = scenarioName ? scenarioName.replace(/[^a-zA-Z0-9_-]/g, '_') : 'scenario';
    const filename = `${safeName}_${timestamp}.xml`;

    return {
      content: response.data,
      filename,
    };
  } catch (error) {
    if (axios.isAxiosError(error)) {
      throw new Error(`Failed to export XML: ${error.response?.data?.message || error.message}`);
    }
    throw error;
  }
};

export const downloadFile = (content: string, filename: string, mimeType: string = 'application/xml'): void => {
  const blob = new Blob([content], { type: mimeType });
  const url = window.URL.createObjectURL(blob);

  const link = document.createElement('a');
  link.href = url;
  link.download = filename;

  document.body.appendChild(link);
  link.click();

  document.body.removeChild(link);
  window.URL.revokeObjectURL(url);
};
