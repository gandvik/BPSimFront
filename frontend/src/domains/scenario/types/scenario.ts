import type { z } from 'zod';

import type { scenarioSchema } from '../schemas/scenarioSchema';

export type ScenarioFormValues = z.infer<typeof scenarioSchema>;

export interface Scenario {
    id: string;
    scenarioName: string;
    warmUpTime: number;
    replicationLength: number;
    numberOfReplications: number;
    timeUnit: string;
}

export interface ScenarioConfig {
    scenarios: Scenario[];
    defaultScenarioId?: string;
}
