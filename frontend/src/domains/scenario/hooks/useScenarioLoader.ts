import { useState } from 'react';

import type { ScenarioFormValues } from '../types/scenario';
import { loadScenarioConfig } from '@/features/simulation/services/saveService';

interface UseScenarioLoaderReturn {
    scenario: ScenarioFormValues | null;
    isLoading: boolean;
    error: string | null;
    loadScenario: (scenarioId: string) => Promise<void>;
}

export const useScenarioLoader = (): UseScenarioLoaderReturn => {
    const [scenario, setScenario] = useState<ScenarioFormValues | null>(null);
    const [isLoading, setIsLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);

    const loadScenario = async (scenarioId: string) => {
        setIsLoading(true);
        setError(null);

        try {
            const response = await loadScenarioConfig(scenarioId);
            setScenario(response.scenario ?? null);
        } catch (err) {
            setError('Failed to load scenario');
            console.error(err);
        } finally {
            setIsLoading(false);
        }
    };

    return { scenario, isLoading, error, loadScenario };
};
