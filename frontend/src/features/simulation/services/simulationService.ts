import axios, { AxiosError } from 'axios';

import { API_ENDPOINTS } from '@/shared/config/api';

export interface CreateSimulationJobRequest {
  scenarioId: string;
}

export interface SimulationJobResponse {
  jobId: string;
  scenarioId: string;
  status: 'QUEUED' | 'RUNNING' | 'FINISHED' | 'FAILED';
  resultMessage?: string;
  errorMessage?: string;
  createdAt: string;
  startedAt?: string;
  finishedAt?: string;
}

export interface ChartPointDto {
  name?: string;
  value?: number;
  binLabel?: string;
  lowerBound?: number;
  upperBound?: number;
  count?: number;
}

export interface SimulationResultDto {
  runId: string;
  status: string;
  startedAt?: string;
  finishedAt?: string;
  currency?: string;
  summary: {
    totalRecords: number;
    processCount?: number;
    completedProcessCount?: number;
    failedProcessCount?: number;
    firstEventAt?: string;
    lastFinishAt?: string;
    unknownLines: number;
    simulationTimeSec?: number;
    totalObservedCost?: number;
  };
  processStats?: {
    avgDurationSec?: number;
    minDurationSec?: number;
    maxDurationSec?: number;
    minCost?: number;
    avgCost?: number;
    maxCost?: number;
    durations?: number[];
  };
  process?: {
    processCount?: number;
    completedCount?: number;
    failedCount?: number;
    avgDurationSec?: number;
    minDurationSec?: number;
    maxDurationSec?: number;
  };
  activities: Array<{
    name: string;
    count: number;
    avgDurationSec?: number;
    minDurationSec?: number;
    maxDurationSec?: number;
    avgWaitingSec?: number;
    minWaitingSec?: number;
    maxWaitingSec?: number;
    avgCost?: number;
  }>;
  resources: Array<{
    name: string;
    blockCount: number;
    availableCount: number;
    observedWorkTimeSec?: number;
    utilizationPercent?: number;
    observedCost?: number;
  }>;
  charts: {
    activityCounts: ChartPointDto[];
    activityAvgDurations: ChartPointDto[];
    resourceBlocks: ChartPointDto[];
    processDurationHistogram: ChartPointDto[];
    processWaitingHistogram: ChartPointDto[];
    processCostHistogram: ChartPointDto[];
    processCycleTimeHistogram: ChartPointDto[];
  };
}

export interface HeatmapDataResponse {
  jobId: string;
  scenarioId: string;
  bpmnXml: string;
  csv: string;
  csvFileName: string;
}

export const createSimulationJob = async (
  scenarioId: string
): Promise<SimulationJobResponse> => {
  try {
    const request: CreateSimulationJobRequest = { scenarioId };
    const response = await axios.post<SimulationJobResponse>(
      API_ENDPOINTS.SIMULATE,
      request
    );
    return response.data;
  } catch (error) {
    if (error instanceof AxiosError) {
      const data = error.response?.data as { message?: string };
      throw new Error(data.message || 'Failed to start simulation');
    }
    throw error;
  }
};

export const runSimulationJob = async (
  jobId: string
): Promise<SimulationResultDto> => {
  try {
    const response = await axios.post<SimulationResultDto>(
      API_ENDPOINTS.RUN_SIMULATION_JOB(jobId)
    );
    return response.data;
  } catch (error) {
    if (error instanceof AxiosError) {
      const data = error.response?.data as { message?: string; detailedMessage?: string };
      throw new Error(data.detailedMessage || data.message || 'Failed to run simulation');
    }
    throw error;
  }
};

export const getSimulationJob = async (
  jobId: string
): Promise<SimulationJobResponse> => {
  try {
    const response = await axios.get<SimulationJobResponse>(
      API_ENDPOINTS.GET_SIMULATION_JOB(jobId)
    );
    return response.data;
  } catch (error) {
    if (error instanceof AxiosError) {
      const data = error.response?.data as { message?: string };
      throw new Error(data.message || 'Failed to get simulation status');
    }
    throw error;
  }
};

export const getHeatmapData = async (
  jobId: string
): Promise<HeatmapDataResponse> => {
  try {
    const response = await axios.get<HeatmapDataResponse>(
      API_ENDPOINTS.GET_HEATMAP_DATA(jobId)
    );
    return response.data;
  } catch (error) {
    if (error instanceof AxiosError) {
      const data = error.response?.data as { message?: string; detailedMessage?: string };
      throw new Error(data.detailedMessage || data.message || 'Failed to load heatmap data');
    }
    throw error;
  }
};

export const pollSimulationStatus = async (
  jobId: string,
  maxAttempts: number = 60,
  intervalMs: number = 1000
): Promise<SimulationJobResponse> => {
  let attempts = 0;

  while (attempts < maxAttempts) {
    const job = await getSimulationJob(jobId);

    if (job.status === 'FINISHED' || job.status === 'FAILED') {
      return job;
    }

    await new Promise((resolve) => setTimeout(resolve, intervalMs));
    attempts++;
  }

  throw new Error('Simulation timeout exceeded');
};
