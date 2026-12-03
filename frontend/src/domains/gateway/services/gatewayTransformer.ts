import type { GatewayFormValues } from '../types/gateway';

export const transformGatewayToNested = (flatValues: GatewayFormValues & { elementId?: string }) => {
    if (!flatValues.flows || flatValues.flows.length === 0) {
        console.warn('Gateway has no flows configured');
        return {
            elementId: flatValues.elementId || '',
            name: flatValues.name,
            flows: [],
            controlParameters: undefined,
        };
    }

    return {
        elementId: flatValues.elementId || '',
        name: flatValues.name,
        flows: flatValues.flows.map((flow) => {
            if (!flow.elementId) {
                throw new Error(`Flow "${flow.name}" is missing elementId. Each flow must reference a real BPMN sequence flow ID.`);
            }
            return {
                elementId: flow.elementId,
                probability: flow.value,
            };
        }),
        controlParameters: undefined,
    };
};
