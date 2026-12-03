import { useState, useCallback } from 'react';

import {
  createSimulationJob,
  getSimulationJob,
  pollSimulationStatus,
  runSimulationJob,
  type SimulationResultDto,
  type SimulationJobResponse,
} from '@/features/simulation/services/simulationService';

interface UseSimulationReturn {
  startSimulation: (scenarioId: string) => Promise<SimulationJobResponse>;
  getSimulationStatus: (jobId: string) => Promise<SimulationJobResponse>;
  isRunning: boolean;
  currentJob: SimulationJobResponse | null;
  simulationResult: SimulationResultDto | null;
  error: string | null;
}

export const useSimulation = (): UseSimulationReturn => {
  const [isRunning, setIsRunning] = useState(false);
  const [currentJob, setCurrentJob] = useState<SimulationJobResponse | null>(null);
  const [simulationResult, setSimulationResult] = useState<SimulationResultDto | null>(null);
  const [error, setError] = useState<string | null>(null);

  const startSimulation = useCallback(async (scenarioId: string): Promise<SimulationJobResponse> => {
    setIsRunning(true);
    setError(null);
    setSimulationResult(null);

    try {
      const job = await createSimulationJob(scenarioId);
      setCurrentJob(job);

      const result = await runSimulationJob(job.jobId);
      setSimulationResult(result);

      const completedJob = await getSimulationJob(job.jobId);
      setCurrentJob(completedJob);

      if (completedJob.status === 'FAILED') {
        setError(completedJob.errorMessage || 'Simulation failed');
      }

      return completedJob;
    } catch (err: any) {
      const errorMessage = err.message || 'Failed to run simulation';
      setError(errorMessage);
      throw err;
    } finally {
      setIsRunning(false);
    }
  }, []);

  const getSimulationStatus = useCallback(async (jobId: string): Promise<SimulationJobResponse> => {
    try {
      const job = await pollSimulationStatus(jobId);
      setCurrentJob(job);

      if (job.status === 'FAILED') {
        setError(job.errorMessage || 'Simulation failed');
      }

      return job;
    } catch (err: any) {
      const errorMessage = err.message || 'Failed to get simulation status';
      setError(errorMessage);
      throw err;
    }
  }, []);

  return {
    startSimulation,
    getSimulationStatus,
    isRunning,
    currentJob,
    simulationResult,
    error,
  };
};
