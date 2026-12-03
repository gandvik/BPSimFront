const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

export { API_BASE_URL };

export const API_ENDPOINTS = {
    UPLOAD: `${API_BASE_URL}/scenarios/upload`,
    SAVE_FROM_FRONTEND: `${API_BASE_URL}/scenarios`,
    UPDATE_SCENARIO_CONFIG: (scenarioId: string) => `${API_BASE_URL}/scenarios/${scenarioId}/config`,
    SIMULATE: `${API_BASE_URL}/simulations`,
    GET_SIMULATION_JOB: (jobId: string) => `${API_BASE_URL}/simulations/${jobId}`,
    RUN_SIMULATION_JOB: (jobId: string) => `${API_BASE_URL}/simulations/${jobId}/run`,
    GET_SIMULATION_RESULT: (jobId: string) => `${API_BASE_URL}/simulations/${jobId}/result`,
    GET_HEATMAP_DATA: (jobId: string) => `${API_BASE_URL}/simulations/${jobId}/heatmap-data`,
    GET_SCENARIO_CONFIG: (processId: string) => `${API_BASE_URL}/scenarios/${processId}/config`,
    EXPORT_XML: (scenarioId: string) => `${API_BASE_URL}/scenarios/${scenarioId}/export-xml`,
} as const;

export const API_CONFIG = {
    TIMEOUT: 30000,
    MAX_FILE_SIZE: 10 * 1024 * 1024,
    ALLOWED_FILE_TYPES: ['.xml', '.bpmn'],
} as const;
