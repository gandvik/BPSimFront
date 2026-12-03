import { useCallback } from 'react';

import type { SavePayload } from '../services/saveService';

import type { CalendarFormValues } from '@/domains/calendar/types/calendar';
import { transformGatewayToNested } from '@/domains/gateway/services/gatewayTransformer';
import type { GatewayFormValues } from '@/domains/gateway/types/gateway';
import { transformResourceToNested } from '@/domains/resource/services/resourceTransformer';
import type { ResourceFormValues } from '@/domains/resource/types/resource';
import type { ScenarioFormValues } from '@/domains/scenario/types/scenario';
import { transformTaskToNested } from '@/domains/task/services/taskTransformer';
import type { TaskFormValues } from '@/domains/task/types/task';

export interface FormDataStore {
    tasks: Map<string, TaskFormValues>;
    resources: Map<string, ResourceFormValues>;
    gateways: Map<string, GatewayFormValues>;
    calendars: Map<string, CalendarFormValues>;
    events?: Map<string, TaskFormValues>;
}

export interface UseSavePayloadBuilderProps {
    formDataStore: React.RefObject<FormDataStore>;
    scenarioMethods: {
        getValues: () => ScenarioFormValues;
    };
    file: File | null;
    fileContent: string | null;
}

interface BuildSavePayloadFromStoreInput {
    formDataStore: FormDataStore;
    scenarioValues: ScenarioFormValues;
    file: File | null;
    fileContent: string | null;
}

export const buildSavePayloadFromStore = ({
    formDataStore,
    scenarioValues,
    file,
    fileContent,
}: BuildSavePayloadFromStoreInput): SavePayload => {
    const tasks = Array.from(formDataStore.tasks.entries()).map(([elementId, taskValues]) =>
        transformTaskToNested({ ...taskValues, elementId })
    );

    const resources = Array.from(formDataStore.resources.entries()).map(([elementId, resourceValues]) =>
        transformResourceToNested({ ...resourceValues, elementId })
    );

    const gateways = Array.from(formDataStore.gateways.entries()).map(([elementId, gatewayValues]) =>
        transformGatewayToNested({ ...gatewayValues, elementId })
    );

    const calendars = Array.from(formDataStore.calendars.entries()).map(([elementId, calendarValues]) => ({
        elementId,
        name: calendarValues.name,
        workingHours: calendarValues.workingHours,
        exceptions: calendarValues.exceptions,
    }));

    return {
        fileName: file?.name,
        processName: file?.name ? file.name.replace(/\.[^/.]+$/, '') : 'Unnamed Process',
        scenarioName: 'Default Scenario',
        bpmnXml: fileContent ?? undefined,
        scenario: scenarioValues,
        tasks,
        resources,
        gateways,
        calendars,
    };
};

export const useSavePayloadBuilder = ({
                                          formDataStore,
                                          scenarioMethods,
                                          file,
                                          fileContent
}: UseSavePayloadBuilderProps) => {
    const buildPayload = useCallback((scenarioValues?: ScenarioFormValues): SavePayload => {
        const values = scenarioValues ?? scenarioMethods.getValues();

        return buildSavePayloadFromStore({
            formDataStore: formDataStore.current,
            scenarioValues: values,
            file,
            fileContent,
        });
    }, [formDataStore, scenarioMethods, file, fileContent]);

    return { buildPayload };
};
