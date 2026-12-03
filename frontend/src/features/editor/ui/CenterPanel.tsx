import { zodResolver } from '@hookform/resolvers/zod';
import ExpandMoreIcon from '@mui/icons-material/ExpandMore';
import { Accordion, AccordionDetails, AccordionSummary, Box, Typography, Paper, Snackbar, Alert, CircularProgress } from '@mui/material';
import { useCallback, useEffect, useMemo, useRef, useState, useImperativeHandle, forwardRef, type ReactNode } from 'react';
import { FormProvider, useForm } from 'react-hook-form';

import { FormActions } from '../ui/forms/shared/FormActions';

import { ExecutionSection } from './ExecutionSection';
import { FileInfoCard } from './FileInfoCard';
import { FileUploadZone } from './FileUploadZone';
import { ResultsSection } from './ResultsSection';
import { SimulationAnalyticsPanel } from './SimulationAnalyticsPanel';
import { TimeSection } from './TimeSection';
import {
    extractCalendarValuesFromXml,
    extractResourceValuesFromXml,
    extractTaskValuesFromXml,
    type ElementIdentity,
} from '../utils/bpsimHydration';
import { convertStoredScenarioCosts } from '../utils/scenarioCurrencyConversion';

import { CalendarForm } from '@/domains/calendar/components/CalendarForm';
import type { CalendarFormValues } from '@/domains/calendar/types/calendar';
import { GatewayForm } from '@/domains/gateway/components/GatewayForm';
import type { GatewayFormValues } from '@/domains/gateway/types/gateway';
import type { ProcessElement } from '@/domains/process/types/ProcessElement';
import type { UploadResponse } from '@/domains/process/types/UploadResponse';
import type { UploadStatus } from '@/domains/process/types/UploadStatus';
import { ResourceForm } from '@/domains/resource/components/ResourceForm';
import type { ResourceFormValues } from '@/domains/resource/types/resource';
import { useScenarioLoader } from '@/domains/scenario/hooks/useScenarioLoader';
import { scenarioSchema } from '@/domains/scenario/schemas/scenarioSchema';
import type { ScenarioFormValues } from '@/domains/scenario/types/scenario';
import { TaskForm } from '@/domains/task/components/TaskForm';
import type { TaskFormValues } from '@/domains/task/types/task';
import { useSavePayloadBuilder } from '@/features/simulation';
import { saveSimulationData, updateScenarioConfig, type SaveResponse } from '@/features/simulation/services/saveService';
import type { SimulationResultDto } from '@/features/simulation/services/simulationService';
import type { Currency } from '@/shared/types/common';
import { normalizeCurrencyCode } from '@/shared/utils/currencyConversion';




interface CenterPanelProps {
    file: File | null;
    fileContent: string | null;
    uploadStatus: UploadStatus;
    onFileSelect: (file: File) => void;
    selectedElement: ProcessElement | null;
    isGlobalSettingsSelected?: boolean;
    responseData?: UploadResponse | null;
    onElementNameUpdate?: (elementId: string, newName: string) => void;
    onScenarioSaved?: (scenarioId: string, scenarioName: string) => void;
    onDeleteElement?: (elementId: string, type: 'RESOURCE' | 'CALENDAR') => void;
    deletedElementIds?: string[];
    simulationResult?: SimulationResultDto | null;
}

export interface CenterPanelRef {
    handleSaveAll: () => Promise<SaveResponse | null | void>;
    getScenarioId: () => string | null;
    getScenarioName: () => string;
    handleAddNewElement: (type: 'RESOURCE' | 'CALENDAR', name: string) => void;
    handleDeleteElement: (elementId: string, type: 'RESOURCE' | 'CALENDAR') => void;
}

const RESOURCE_TYPE = 'RESOURCE';
const CALENDAR_TYPE = 'CALENDAR';
const GATEWAY_TYPE = 'GATEWAY';
const TASK_TYPE = 'TASK';

const DEFAULT_SCENARIO_VALUES: ScenarioFormValues = {
    runCount: 1,
    randomSeed: undefined,
    warmupPeriod: 0,
    startTime: undefined,
    duration: 24,
    timeUnit: 'Hours',
    resultFrequency: 1,
    cumulativeResults: true,
    tracing: false,
    tracingFormat: 'CSV',
    baseCurrency: 'USD',
    scenarioName: undefined,
    warmUpTime: undefined,
    replicationLength: undefined,
    numberOfReplications: undefined,
    elementId: undefined,
};

const normalizeScenarioTimeUnit = (value?: string | null): ScenarioFormValues['timeUnit'] => {
    const normalized = value ? value.charAt(0).toUpperCase() + value.slice(1).toLowerCase() : '';
    return ['Seconds', 'Minutes', 'Hours', 'Days'].includes(normalized)
        ? normalized as ScenarioFormValues['timeUnit']
        : DEFAULT_SCENARIO_VALUES.timeUnit;
};

const normalizeScenarioCurrency = (value?: string | null): ScenarioFormValues['baseCurrency'] => {
    const normalized = value?.toUpperCase();
    return normalized && ['USD', 'EUR', 'RUB', 'GBP', 'CHF', 'JPY', 'CNY'].includes(normalized)
        ? normalized as ScenarioFormValues['baseCurrency']
        : DEFAULT_SCENARIO_VALUES.baseCurrency;
};

const normalizeTracingFormat = (value?: string | null): ScenarioFormValues['tracingFormat'] => {
    const normalized = value?.toUpperCase();
    return normalized && ['CSV', 'JSON', 'XML'].includes(normalized)
        ? normalized as ScenarioFormValues['tracingFormat']
        : DEFAULT_SCENARIO_VALUES.tracingFormat;
};

const formatScenarioStartTime = (startTime?: string | null): string | undefined => {
    if (!startTime) return undefined;
    const date = new Date(startTime);
    if (Number.isNaN(date.getTime())) return undefined;
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    const hours = String(date.getHours()).padStart(2, '0');
    const minutes = String(date.getMinutes()).padStart(2, '0');
    return `${year}-${month}-${day}T${hours}:${minutes}`;
};

const findFirstByLocalName = (root: Element | Document | null | undefined, localName: string): Element | null => {
    if (!root) return null;
    const nodes = root.getElementsByTagNameNS('*', localName);
    return nodes.length > 0 ? nodes[0] as Element : null;
};

const readFixedValue = (parent: Element | null, parameterName: string): number | undefined => {
    if (!parent) return undefined;
    const parameter = findFirstByLocalName(parent, parameterName);
    const fixedValue = findFirstByLocalName(parameter ?? parent, 'FixedValue')?.textContent;
    const parsed = Number(fixedValue);
    return Number.isFinite(parsed) ? parsed : undefined;
};

const readBooleanValue = (parent: Element, attributeName: string, childName: string, fallback: boolean): boolean => {
    const attributeValue = parent.getAttribute(attributeName);
    if (attributeValue !== null) {
        return attributeValue === 'true';
    }
    const childValue = findFirstByLocalName(parent, childName)?.textContent?.trim().toLowerCase();
    if (childValue === 'true') return true;
    if (childValue === 'false') return false;
    return fallback;
};

const parseIsoDurationToHours = (value?: string | null): number | undefined => {
    if (!value) return undefined;
    const match = value.trim().match(/^P(?:(\d+(?:\.\d+)?)W)?(?:(\d+(?:\.\d+)?)D)?(?:T(?:(\d+(?:\.\d+)?)H)?(?:(\d+(?:\.\d+)?)M)?(?:(\d+(?:\.\d+)?)S)?)?$/i);
    if (!match) return undefined;
    const [, weeks, days, hours, minutes, seconds] = match;
    const totalHours =
        (Number(weeks || 0) * 7 * 24)
        + (Number(days || 0) * 24)
        + Number(hours || 0)
        + (Number(minutes || 0) / 60)
        + (Number(seconds || 0) / 3600);
    return totalHours > 0 ? totalHours : undefined;
};

const normalizeDurationValue = (
    value: number | undefined,
    timeUnit: ScenarioFormValues['timeUnit'],
): { duration?: number; timeUnit: ScenarioFormValues['timeUnit'] } => {
    if (value === undefined) {
        return { duration: undefined, timeUnit };
    }
    if (value <= 8760) {
        return { duration: value, timeUnit };
    }
    if (timeUnit === 'Seconds') {
        return { duration: value / 3600, timeUnit: 'Hours' };
    }
    if (timeUnit === 'Minutes') {
        return { duration: value / 60, timeUnit: 'Hours' };
    }
    return { duration: DEFAULT_SCENARIO_VALUES.duration, timeUnit: DEFAULT_SCENARIO_VALUES.timeUnit };
};

const parseXmlDocument = (xml: string | null): Document | null => {
    if (!xml) return null;
    const document = new DOMParser().parseFromString(xml, 'application/xml');
    return document.getElementsByTagName('parsererror').length > 0 ? null : document;
};

const extractOutgoingFlowsFromXml = (xml: string | null, gatewayId: string) => {
    const document = parseXmlDocument(xml);
    if (!document) return [];

    return Array.from(document.getElementsByTagNameNS('*', 'sequenceFlow'))
        .filter((flow) => flow.getAttribute('sourceRef') === gatewayId)
        .map((flow) => ({
            elementId: flow.getAttribute('id') ?? '',
            name: flow.getAttribute('name') || flow.getAttribute('id') || `Flow_${gatewayId}`,
        }))
        .filter((flow) => flow.elementId);
};

const extractOutgoingFlowsFromElements = (elements: readonly any[], gatewayId: string) =>
    elements
        .filter((element: any) => element.type === 'SEQUENCE_FLOW' && element.sourceRef === gatewayId)
        .map((flow: any) => ({
            elementId: flow.id,
            name: flow.name || flow.id || `Flow_${gatewayId}`,
        }))
        .filter((flow: any) => flow.elementId);

const determineGatewayTypeFromXml = (xml: string | null, gatewayId: string): GatewayFormValues['gatewayType'] => {
    const document = parseXmlDocument(xml);
    if (!document) return 'XOR';

    const allGateways = [
        ...Array.from(document.getElementsByTagNameNS('*', 'exclusiveGateway')),
        ...Array.from(document.getElementsByTagNameNS('*', 'parallelGateway')),
        ...Array.from(document.getElementsByTagNameNS('*', 'inclusiveGateway')),
        ...Array.from(document.getElementsByTagNameNS('*', 'eventBasedGateway')),
    ];

    const gateway = allGateways.find((item) => item.getAttribute('id') === gatewayId);
    if (!gateway) return 'XOR';

    switch (gateway.localName) {
        case 'parallelGateway':
            return 'AND';
        case 'inclusiveGateway':
            return 'OR';
        default:
            return 'XOR';
    }
};

const extractFlowProbabilitiesFromXml = (xml: string | null): Map<string, number> => {
    const probabilities = new Map<string, number>();
    if (!xml) return probabilities;

    const document = parseXmlDocument(xml);
    if (!document) {
        return probabilities;
    }

    const elementParameters = [
        ...Array.from(document.getElementsByTagNameNS('*', 'ElementParameters')),
        ...Array.from(document.getElementsByTagNameNS('*', 'ElementParameter')),
    ];
    elementParameters.forEach((elementParameter) => {
        const elementRef = elementParameter.getAttribute('elementRef');
        if (!elementRef || probabilities.has(elementRef)) return;
        const probabilityElement = findFirstByLocalName(elementParameter, 'Probability');
        const fixedValue = findFirstByLocalName(probabilityElement ?? elementParameter, 'FixedValue')?.textContent;
        const probability = Number(fixedValue);
        if (Number.isFinite(probability)) {
            probabilities.set(elementRef, probability);
        }
    });

    return probabilities;
};

const extractScenarioValuesFromXml = (xml: string | null): ScenarioFormValues => {
    if (!xml) return DEFAULT_SCENARIO_VALUES;

    const document = new DOMParser().parseFromString(xml, 'application/xml');
    if (document.querySelector('parsererror')) {
        return DEFAULT_SCENARIO_VALUES;
    }

    const scenarioParameters = findFirstByLocalName(document, 'ScenarioParameters');
    if (!scenarioParameters) {
        return DEFAULT_SCENARIO_VALUES;
    }

    const baseTimeUnit = normalizeScenarioTimeUnit(scenarioParameters?.getAttribute('baseTimeUnit'));
    const durationFixed = readFixedValue(scenarioParameters, 'Duration');
    const durationIso = parseIsoDurationToHours(findFirstByLocalName(scenarioParameters ?? document, 'Duration')?.textContent);
    const normalizedDuration = normalizeDurationValue(durationFixed ?? durationIso, durationFixed !== undefined ? baseTimeUnit : 'Hours');
    const randomSeed = scenarioParameters?.getAttribute('randomSeed');
    const parsedRandomSeed = randomSeed === null ? undefined : Number(randomSeed);
    const bpsimRunCount = Number(scenarioParameters?.getAttribute('processInstances'));

    return {
        ...DEFAULT_SCENARIO_VALUES,
        runCount: Number.isFinite(bpsimRunCount) && bpsimRunCount > 0 ? bpsimRunCount : DEFAULT_SCENARIO_VALUES.runCount,
        randomSeed: Number.isFinite(parsedRandomSeed) ? parsedRandomSeed : DEFAULT_SCENARIO_VALUES.randomSeed,
        warmupPeriod: readFixedValue(scenarioParameters, 'WarmupPeriod') ?? DEFAULT_SCENARIO_VALUES.warmupPeriod,
        startTime: formatScenarioStartTime(scenarioParameters?.getAttribute('startDateTime')),
        duration: normalizedDuration.duration ?? DEFAULT_SCENARIO_VALUES.duration,
        timeUnit: normalizedDuration.timeUnit,
        resultFrequency: readFixedValue(scenarioParameters, 'ResultInterval') ?? DEFAULT_SCENARIO_VALUES.resultFrequency,
        cumulativeResults: scenarioParameters
            ? readBooleanValue(scenarioParameters, 'cumulativeResults', 'CumulativeResults', DEFAULT_SCENARIO_VALUES.cumulativeResults)
            : DEFAULT_SCENARIO_VALUES.cumulativeResults,
        tracing: scenarioParameters?.getAttribute('traceOutput') === 'true',
        tracingFormat: normalizeTracingFormat(scenarioParameters?.getAttribute('traceFormat')),
        baseCurrency: normalizeScenarioCurrency(scenarioParameters?.getAttribute('baseCurrency')),
    };
};

const editablePanelSx = {
    flex: 1,
    border: '1px solid',
    borderColor: 'divider',
    borderRadius: 4,
    p: 0,
    background: 'linear-gradient(145deg, rgba(255,255,255,0.075), rgba(255,255,255,0.025))',
    overflow: 'auto',
    minHeight: 560,
};

interface EditableElementPanelProps {
    title: string;
    subtitle: string;
    children: ReactNode;
}

const EditableElementPanel = ({ title, subtitle, children }: EditableElementPanelProps) => (
    <Paper elevation={0} sx={editablePanelSx}>
        <Box
            sx={{
                px: { xs: 2, md: 3 },
                py: 2,
                borderBottom: '1px solid',
                borderColor: 'divider',
            }}
        >
            <Typography variant="h5" fontWeight={800}>
                {title}
            </Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                {subtitle}
            </Typography>
        </Box>
        <Box sx={{ p: { xs: 2, md: 3 }, minHeight: 0 }}>
            {children}
        </Box>
    </Paper>
);

export const CenterPanel = forwardRef<CenterPanelRef, CenterPanelProps>(({
    file,
    fileContent,
    uploadStatus,
    onFileSelect,
    selectedElement,
    isGlobalSettingsSelected = false,
    responseData,
    onElementNameUpdate,
    onScenarioSaved,
    onDeleteElement,
    deletedElementIds = [],
    simulationResult,
}, ref) => {
    const isFileUploaded = !!file;
    const isResourceSelected = selectedElement?.type === RESOURCE_TYPE;
    const isGatewaySelected = selectedElement?.type === GATEWAY_TYPE;
    const isCalendarSelected = selectedElement?.type === CALENDAR_TYPE;
    const isTaskSelected = selectedElement?.type === TASK_TYPE;

    const [isSaving, setIsSaving] = useState(false);
    const [currentScenarioId, setCurrentScenarioId] = useState<string | null>(null);
    const [currentScenarioName, setCurrentScenarioName] = useState<string>('');
    const lastSavedPayloadSignatureRef = useRef<string | null>(null);
    const lastSavedBaseCurrencyRef = useRef<Currency>(normalizeCurrencyCode(DEFAULT_SCENARIO_VALUES.baseCurrency));
    const [snackbar, setSnackbar] = useState<{
        open: boolean;
        message: string;
        severity: 'success' | 'error';
    }>({ open: false, message: '', severity: 'success' });

    const { isLoading: isLoadingScenario, error: loadError, loadScenario, scenario: scenarioData } = useScenarioLoader();

        const formDataStore = useRef({
        tasks: new Map(),
        resources: new Map(),
        gateways: new Map(),
        calendars: new Map(),
        events: new Map(),
    });

    const calendarOptions = useMemo(() => {

        const fileCalendars = responseData?.elements
            ?.filter(elem => elem.type.toUpperCase().includes(CALENDAR_TYPE))
            ?.filter(elem => {
                const isDeleted = deletedElementIds.includes(elem.id);
                return !isDeleted;
            })
            ?.map(elem => elem.name || elem.id) || [];

        const localCalendars = Array.from(formDataStore.current.calendars.values())
            .filter(cal => !deletedElementIds.includes(cal.elementId))
            .map(cal => cal.name);

        const result = [...new Set([...fileCalendars, ...localCalendars])];
        return result;
    }, [responseData, formDataStore.current.calendars.size, deletedElementIds]);

    const resourceOptions = useMemo(() => {

        const fileResources = responseData?.elements
            ?.filter(elem => elem.type.toUpperCase().includes(RESOURCE_TYPE))
            ?.filter(elem => {
                const isDeleted = deletedElementIds.includes(elem.id);
                return !isDeleted;
            })
            ?.map(elem => ({ id: elem.id, name: elem.name || elem.id })) || [];

        const localResources = Array.from(formDataStore.current.resources.values())
            .filter(res => !deletedElementIds.includes(res.elementId))
            .map(res => ({ id: res.elementId || '', name: res.name }));

        const result = [...new Map([...fileResources, ...localResources].map(item => [item.id, item])).values()];
        return result;
    }, [responseData, formDataStore.current.resources.size, deletedElementIds]);

    const buildGatewayValues = useCallback((element: Pick<ProcessElement, 'id' | 'name'>, savedGateway?: GatewayFormValues): GatewayFormValues => {
        const allElements = responseData?.elements || [];
        const flowProbabilities = extractFlowProbabilitiesFromXml(fileContent);
        const gatewayType = determineGatewayTypeFromXml(fileContent, element.id);
        const outgoingFlows = extractOutgoingFlowsFromXml(fileContent, element.id);
        const resolvedFlows = outgoingFlows.length > 0
            ? outgoingFlows
            : extractOutgoingFlowsFromElements(allElements, element.id);

        if (resolvedFlows.length === 0) {
            console.warn(`No outgoing sequenceFlow found for gateway ${element.id}.`);
            return {
                elementId: element.id,
                name: savedGateway?.name ?? element.name,
                gatewayType: savedGateway?.gatewayType ?? gatewayType,
                flows: [],
            };
        }

        const defaultProbability = gatewayType === 'AND' ? 1 : 1 / resolvedFlows.length;
        const savedFlowsById = new Map(
            (savedGateway?.flows ?? [])
                .filter((flow) => flow.elementId)
                .map((flow) => [flow.elementId as string, flow]),
        );

        return {
            elementId: element.id,
            name: savedGateway?.name ?? element.name,
            gatewayType: savedGateway?.gatewayType ?? gatewayType,
            flows: resolvedFlows.map((flow) => {
                const savedFlow = savedFlowsById.get(flow.elementId);
                return {
                    name: savedFlow?.name ?? flow.name,
                    elementId: flow.elementId,
                    value: savedFlow?.value ?? flowProbabilities.get(flow.elementId) ?? defaultProbability,
                };
            }),
        };
    }, [fileContent, responseData?.elements]);

    const getGatewayInitialValues = useCallback((): GatewayFormValues => {
        if (!selectedElement) {
            return {
                name: '',
                gatewayType: 'XOR',
                flows: [],
            };
        }

        const savedGateway = formDataStore.current.gateways.get(selectedElement.id);
        return buildGatewayValues(selectedElement, savedGateway);
    }, [buildGatewayValues, selectedElement]);

    const mergeGatewayFlowMetadata = useCallback((values: GatewayFormValues): GatewayFormValues => {
        const baseGateway = formDataStore.current.gateways.get(selectedElement?.id ?? '') ?? getGatewayInitialValues();
        const baseFlows = baseGateway.flows ?? [];

        return {
            ...values,
            flows: (values.flows ?? []).map((flow, index) => ({
                ...flow,
                elementId: flow.elementId ?? baseFlows[index]?.elementId ?? '',
                name: flow.name ?? baseFlows[index]?.name ?? '',
            })),
        };
    }, [getGatewayInitialValues, selectedElement?.id]);

    const scenarioMethods = useForm<ScenarioFormValues>({
        resolver: zodResolver(scenarioSchema) as any,
        mode: 'onBlur',
        defaultValues: DEFAULT_SCENARIO_VALUES,
    });

    useEffect(() => {
        const elements = responseData?.elements ?? [];
        formDataStore.current = {
            tasks: extractTaskValuesFromXml(fileContent, elements),
            resources: extractResourceValuesFromXml(fileContent),
            gateways: new Map(
                elements
                    .filter((element) => element.type === GATEWAY_TYPE)
                    .map((element) => [element.id, buildGatewayValues(element)]),
            ),
            calendars: extractCalendarValuesFromXml(fileContent),
            events: new Map(),
        };
        setCurrentScenarioId(null);
        setCurrentScenarioName('');
        lastSavedPayloadSignatureRef.current = null;
        const extractedScenarioValues = extractScenarioValuesFromXml(fileContent);
        lastSavedBaseCurrencyRef.current = normalizeCurrencyCode(extractedScenarioValues.baseCurrency);
        scenarioMethods.reset(extractedScenarioValues);
    }, [buildGatewayValues, fileContent, responseData?.fileName, scenarioMethods]);

    useEffect(() => {
        if (scenarioData) {

            const formValues: ScenarioFormValues = {
                runCount: scenarioData.runCount || DEFAULT_SCENARIO_VALUES.runCount,
                randomSeed: scenarioData.randomSeed,
                warmupPeriod: scenarioData.warmupPeriod || DEFAULT_SCENARIO_VALUES.warmupPeriod,
                startTime: formatScenarioStartTime(scenarioData.startTime),
                duration: scenarioData.duration || DEFAULT_SCENARIO_VALUES.duration,
                timeUnit: normalizeScenarioTimeUnit(scenarioData.timeUnit),
                resultFrequency: scenarioData.resultFrequency || DEFAULT_SCENARIO_VALUES.resultFrequency,
                cumulativeResults: scenarioData.cumulativeResults !== undefined
                    ? scenarioData.cumulativeResults
                    : DEFAULT_SCENARIO_VALUES.cumulativeResults,
                tracing: scenarioData.tracing !== undefined
                    ? scenarioData.tracing
                    : DEFAULT_SCENARIO_VALUES.tracing,
                tracingFormat: (scenarioData.tracingFormat?.toUpperCase() || DEFAULT_SCENARIO_VALUES.tracingFormat) as ScenarioFormValues['tracingFormat'],
                baseCurrency: normalizeScenarioCurrency(scenarioData.baseCurrency),
            };

            scenarioMethods.reset(formValues);
            lastSavedBaseCurrencyRef.current = normalizeCurrencyCode(formValues.baseCurrency);
        }
    }, [scenarioData, scenarioMethods]);

    const { buildPayload } = useSavePayloadBuilder({
        formDataStore,
        scenarioMethods,
        file,
        fileContent,
    });

    const showSnackbar = useCallback((message: string, severity: 'success' | 'error') => {
        setSnackbar({ open: true, message, severity });
    }, []);

    const handleCloseSnackbar = useCallback(() => {
        setSnackbar(prev => ({ ...prev, open: false }));
    }, []);

    const handleSave = useCallback(async (scenarioValues?: ScenarioFormValues) => {
        if (!responseData) {
            showSnackbar('Ошибка: нет данных для сохранения', 'error');
            return;
        }

        const effectiveScenarioValues = scenarioValues ?? scenarioMethods.getValues();
        const previousCurrency = lastSavedBaseCurrencyRef.current;
        const nextCurrency = normalizeCurrencyCode(effectiveScenarioValues.baseCurrency);
        const shouldConvertCurrency = previousCurrency !== nextCurrency;
        const originalTasks = shouldConvertCurrency ? new Map(formDataStore.current.tasks) : null;
        const originalResources = shouldConvertCurrency ? new Map(formDataStore.current.resources) : null;

        if (shouldConvertCurrency) {
            const converted = convertStoredScenarioCosts(
                formDataStore.current.tasks,
                formDataStore.current.resources,
                previousCurrency,
                nextCurrency,
            );
            formDataStore.current.tasks = converted.tasks;
            formDataStore.current.resources = converted.resources;
        }

        setIsSaving(true);
        try {
            const payload = buildPayload(effectiveScenarioValues);
            const payloadSignature = JSON.stringify(payload);

            if (currentScenarioId && lastSavedPayloadSignatureRef.current === payloadSignature) {
                return {
                    scenarioId: currentScenarioId,
                    scenarioName: currentScenarioName || payload.scenarioName || 'Default Scenario',
                    processId: '',
                    processName: payload.processName || '',
                    createdAt: '',
                } as SaveResponse;
            }

            let result: SaveResponse;
            if (currentScenarioId) {
                result = await updateScenarioConfig(currentScenarioId, payload);
            } else {
                result = await saveSimulationData(payload);
            }

            if (result && result.scenarioId) {
                setCurrentScenarioId(result.scenarioId);
                setCurrentScenarioName(result.scenarioName);
                lastSavedPayloadSignatureRef.current = payloadSignature;
                lastSavedBaseCurrencyRef.current = nextCurrency;

                if (onScenarioSaved) {
                    onScenarioSaved(result.scenarioId, result.scenarioName);
                }

                showSnackbar(`Сценарий "${result.scenarioName}" успешно сохранен`, 'success');
                return result;
            }
        } catch (error: any) {
            console.error('Save error:', error);
            if (originalTasks) {
                formDataStore.current.tasks = originalTasks;
            }
            if (originalResources) {
                formDataStore.current.resources = originalResources;
            }
            showSnackbar(error.message || 'Не удалось сохранить данные', 'error');
        } finally {
            setIsSaving(false);
        }
        return null;
    }, [responseData, buildPayload, showSnackbar, onScenarioSaved, currentScenarioId, currentScenarioName, scenarioMethods]);

    const handleScenarioReset = () => {
        scenarioMethods.reset(DEFAULT_SCENARIO_VALUES);
    };

        const handleScenarioSubmit = useCallback(async (values: ScenarioFormValues) => {

        if (!responseData) {
            console.error('No responseData!');
            showSnackbar('Ошибка: нет данных процесса. Загрузите BPMN файл.', 'error');
            return;
        }

        const previousCurrency = lastSavedBaseCurrencyRef.current;
        const nextCurrency = normalizeCurrencyCode(values.baseCurrency);
        const shouldConvertCurrency = previousCurrency !== nextCurrency;
        const originalTasks = shouldConvertCurrency ? new Map(formDataStore.current.tasks) : null;
        const originalResources = shouldConvertCurrency ? new Map(formDataStore.current.resources) : null;

        if (shouldConvertCurrency) {
            const converted = convertStoredScenarioCosts(
                formDataStore.current.tasks,
                formDataStore.current.resources,
                previousCurrency,
                nextCurrency,
            );
            formDataStore.current.tasks = converted.tasks;
            formDataStore.current.resources = converted.resources;
        }

        setIsSaving(true);
        try {
            const payload = buildPayload(values);
            const payloadSignature = JSON.stringify(payload);

            let result: SaveResponse;
            if (currentScenarioId && lastSavedPayloadSignatureRef.current === payloadSignature) {
                result = {
                    scenarioId: currentScenarioId,
                    scenarioName: currentScenarioName || payload.scenarioName || 'Default Scenario',
                    processId: '',
                    processName: payload.processName || '',
                    createdAt: '',
                } as SaveResponse;
            } else if (currentScenarioId) {
                result = await updateScenarioConfig(currentScenarioId, payload);
            } else {
                result = await saveSimulationData(payload);
            }

            if (result && result.scenarioId) {
                setCurrentScenarioId(result.scenarioId);
                setCurrentScenarioName(result.scenarioName);
                lastSavedPayloadSignatureRef.current = payloadSignature;
                lastSavedBaseCurrencyRef.current = nextCurrency;

                if (onScenarioSaved) {
                    onScenarioSaved(result.scenarioId, result.scenarioName);
                }

                showSnackbar(`Сценарий "${result.scenarioName}" успешно сохранен`, 'success');
                scenarioMethods.reset(values);
            } else {
                console.error('Invalid result from server:', result);
                showSnackbar('Ошибка: сервер вернул некорректный ответ', 'error');
            }
        } catch (error: any) {
            console.error('Save error details:', error);
            console.error('Error response:', error.response?.data);
            if (originalTasks) {
                formDataStore.current.tasks = originalTasks;
            }
            if (originalResources) {
                formDataStore.current.resources = originalResources;
            }
            const errorMessage = error.response?.data?.detailedMessage
                || error.response?.data?.message
                || error.message
                || 'Не удалось сохранить данные';
            showSnackbar(errorMessage, 'error');
        } finally {
            setIsSaving(false);
        }
    }, [responseData, buildPayload, showSnackbar, scenarioMethods, onScenarioSaved, currentScenarioId, currentScenarioName]);


    const handleTaskSubmit = useCallback(async (values: TaskFormValues) => {

        if (!selectedElement || !responseData) {
            showSnackbar('Ошибка: нет данных для сохранения', 'error');
            return;
        }

        const valuesWithId: TaskFormValues = {
            ...values,
            id: values.id ?? selectedElement.id,
            name: values.name ?? selectedElement.name,
        };

        formDataStore.current.tasks.set(selectedElement.id, valuesWithId);

        const oldName = selectedElement.name;
        const newName = valuesWithId.name;

        if (oldName !== newName && onElementNameUpdate) {
            onElementNameUpdate(selectedElement.id, newName);
        }

        return handleSave();
    }, [selectedElement, onElementNameUpdate, responseData, handleSave, showSnackbar]);

        const handleResourceSubmit = useCallback(async (values: ResourceFormValues) => {

        if (!selectedElement) {
            console.error('No element selected!');
            showSnackbar('Ошибка: элемент не выбран', 'error');
            return;
        }

        if (!responseData) {
            console.error('No responseData available!');
            showSnackbar('Ошибка: нет данных для сохранения', 'error');
            return;
        }

        const valuesWithId = {
            ...values,
            elementId: values.elementId || selectedElement.id,
        };

        formDataStore.current.resources.set(selectedElement.id, valuesWithId);

        const oldName = selectedElement.name;
        const newName = valuesWithId.name;

        if (oldName !== newName && onElementNameUpdate) {
            onElementNameUpdate(selectedElement.id, newName);
        }

        await handleSave();
    }, [selectedElement, onElementNameUpdate, responseData, handleSave, showSnackbar]);


    const handleGatewaySubmit = useCallback(async (values: GatewayFormValues) => {

        if (!selectedElement) {
            console.error('No element selected!');
            showSnackbar('Ошибка: элемент не выбран', 'error');
            return;
        }

        if (!responseData) {
            console.error('No responseData available!');
            showSnackbar('Ошибка: нет данных для сохранения', 'error');
            return;
        }

        const valuesWithId: GatewayFormValues = {
            ...mergeGatewayFlowMetadata(values),
            elementId: values.elementId ?? selectedElement.id,
            name: values.name ?? selectedElement.name,
        };

        formDataStore.current.gateways.set(selectedElement.id, valuesWithId);

        const oldName = selectedElement.name;
        const newName = valuesWithId.name;

        if (oldName !== newName && onElementNameUpdate) {
            onElementNameUpdate(selectedElement.id, newName);
        }

        await handleSave();
    }, [selectedElement, onElementNameUpdate, responseData, handleSave, showSnackbar, mergeGatewayFlowMetadata]);

    const handleEventSubmit = useCallback(async (values: TaskFormValues) => {
        if (!selectedElement || !responseData) {
            showSnackbar('Ошибка: нет данных для сохранения', 'error');
            return;
        }
        formDataStore.current.events.set(selectedElement.id, values);
        await handleSave();
    }, [selectedElement, responseData, handleSave, showSnackbar]);

    const handleCalendarSubmit = useCallback(async (values: CalendarFormValues) => {

        if (!selectedElement || !responseData) {
            showSnackbar('Ошибка: нет данных для сохранения', 'error');
            return;
        }

        const valuesWithId: CalendarFormValues = {
            ...values,
            id: values.id ?? selectedElement.id,
            elementId: values.elementId ?? selectedElement.id,
            name: values.name ?? selectedElement.name,
            isDefault: values.isDefault ?? selectedElement.id === 'DEFAULT_TIMETABLE',
        };

        formDataStore.current.calendars.set(selectedElement.id, valuesWithId);

        const oldName = selectedElement.name;
        const newName = valuesWithId.name;

        if (oldName !== newName && onElementNameUpdate) {
            onElementNameUpdate(selectedElement.id, newName);
        }

        await handleSave();
    }, [selectedElement, onElementNameUpdate, responseData, handleSave, showSnackbar]);

    const handleSaveAll = useCallback(async () => {
        if (!responseData) {
            showSnackbar('Нет данных для сохранения', 'error');
            return;
        }

        if (isGlobalSettingsSelected) {
            return scenarioMethods.handleSubmit(handleScenarioSubmit)();
        }

        return handleSave();
    }, [responseData, isGlobalSettingsSelected, scenarioMethods, handleScenarioSubmit, handleSave, showSnackbar]);

            useImperativeHandle(ref, () => ({
        handleSaveAll,
        getScenarioId: () => currentScenarioId,
        getScenarioName: () => currentScenarioName,
        handleAddNewElement: (type: 'RESOURCE' | 'CALENDAR', name: string) => {
            const newElementId = `${type.toLowerCase()}_${Date.now()}`;

            if (type === 'RESOURCE') {
                const firstCalendar = calendarOptions.length > 0 ? calendarOptions[0] : '';
                const defaultResourceValues: ResourceFormValues = {
                    elementId: newElementId,
                    name: name,
                    description: '',
                    quantity: 1,
                    costPerHour: undefined,
                    workingCalendar: firstCalendar,
                };
                formDataStore.current.resources.set(newElementId, defaultResourceValues);
            } else if (type === 'CALENDAR') {
                const defaultCalendarValues: CalendarFormValues = {
                    elementId: newElementId,
                    id: newElementId,
                    name: name,
                    isDefault: false,
                    workingHours: {
                        MON: [],
                        TUE: [],
                        WED: [],
                        THU: [],
                        FRI: [],
                        SAT: [],
                        SUN: [],
                    },
                    exceptions: [],
                };
                formDataStore.current.calendars.set(newElementId, defaultCalendarValues);
            }
        },
        handleDeleteElement: (elementId: string, type: 'RESOURCE' | 'CALENDAR') => {

            if (type === 'RESOURCE') {
                formDataStore.current.resources.delete(elementId);
            } else if (type === 'CALENDAR') {
                formDataStore.current.calendars.delete(elementId);
            }
        },

    }));




    const handleExport = () => {
    };

    const handleRun = () => {
    };

    return (
        <Box sx={{ height: '100%', display: 'flex', flexDirection: 'column', p: 3 }}>
            {!isFileUploaded ? (
                <FileUploadZone
                    onFileSelect={onFileSelect}
                    status={uploadStatus}
                    onInvalidFile={(message) => showSnackbar(message, 'error')}
                />
            ) : isGlobalSettingsSelected ? (
                <FormProvider {...scenarioMethods}>
                    <Paper
                        component="form"
                        onSubmit={scenarioMethods.handleSubmit(handleScenarioSubmit)}
                        elevation={0}
                        sx={{
                            flex: '0 0 auto',
                            border: '1px solid',
                            borderColor: 'divider',
                            borderRadius: 4,
                            p: 0,
                            background:
                                'linear-gradient(145deg, rgba(255,255,255,0.075), rgba(255,255,255,0.025))',
                            overflow: 'visible',
                            minHeight: 'auto',
                        }}
                    >
                        <Accordion
                            defaultExpanded
                            disableGutters
                            elevation={0}
                            sx={{
                                bgcolor: 'transparent',
                                color: 'inherit',
                                borderRadius: 4,
                                overflow: 'hidden',
                                '&::before': { display: 'none' },
                            }}
                        >
                            <AccordionSummary
                                expandIcon={<ExpandMoreIcon sx={{ color: 'text.primary' }} />}
                                sx={{
                                    minHeight: 64,
                                    px: { xs: 2, md: 3 },
                                    py: 1,
                                    borderBottom: '1px solid',
                                    borderColor: 'divider',
                                    '& .MuiAccordionSummary-content': {
                                        my: 1,
                                        alignItems: 'center',
                                    },
                                }}
                            >
                                <Box sx={{ minWidth: 0 }}>
                                    <Typography variant="h5" fontWeight={800}>
                                        Глобальные настройки сценария
                                    </Typography>
                                    <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                                        Нажмите, чтобы раскрыть или свернуть параметры запуска симуляции.
                                    </Typography>
                                </Box>
                            </AccordionSummary>
                            <AccordionDetails sx={{ p: { xs: 2, md: 3 } }}>
                        <Box
                            sx={{
                                display: 'none',
                                justifyContent: 'space-between',
                                alignItems: { xs: 'flex-start', md: 'center' },
                                flexDirection: { xs: 'column', md: 'row' },
                                gap: 1,
                                mb: 2.5,
                            }}
                        >
                            <Box>
                                <Typography variant="h5" fontWeight={800}>
                                    Глобальные настройки сценария
                                </Typography>
                                <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                                    Общие параметры запуска, времени выполнения и формата результатов симуляции.
                                </Typography>
                            </Box>
                            {currentScenarioName ? (
                                <Typography
                                    variant="caption"
                                    sx={{
                                        px: 1.25,
                                        py: 0.75,
                                        borderRadius: 999,
                                        bgcolor: 'rgba(255,255,255,0.08)',
                                        color: 'text.secondary',
                                    }}
                                >
                                    {currentScenarioName}
                                </Typography>
                            ) : null}
                        </Box>
                        <Typography variant="h6" fontWeight="bold" gutterBottom sx={{ display: 'none' }}>
                            Глобальные настройки сценария
                        </Typography>

                        {isLoadingScenario && (
                            <Box sx={{ display: 'flex', justifyContent: 'center', alignItems: 'center', py: 4 }}>
                                <CircularProgress />
                                <Typography sx={{ ml: 2 }}>Загрузка настроек сценария...</Typography>
                            </Box>
                        )}

                        {loadError && (
                            <Alert severity="error" sx={{ mb: 2 }}>
                                {loadError}
                            </Alert>
                        )}

                        {!isLoadingScenario && !loadError && (
                            <>
                                <Box
                                    sx={{
                                        display: 'grid',
                                        gridTemplateColumns: {
                                            xs: '1fr',
                                            lg: 'repeat(3, minmax(230px, 1fr))',
                                        },
                                        alignItems: 'stretch',
                                        gap: 2,
                                        flex: 1,
                                    }}
                                >
                                    <ExecutionSection />
                                    <TimeSection />
                                    <ResultsSection />
                                </Box>
                                <Box
                                    sx={{
                                        position: 'sticky',
                                        bottom: 0,
                                        mt: 3,
                                        pt: 2,
                                        pb: 0.5,
                                        borderTop: '1px solid',
                                        borderColor: 'divider',
                                        backgroundColor: 'background.paper',
                                        backdropFilter: 'blur(10px)',
                                    }}
                                >
                                    <FormActions
                                        onReset={handleScenarioReset}
                                        onSubmit={scenarioMethods.handleSubmit(handleScenarioSubmit)}
                                        isValid={scenarioMethods.formState.isValid}
                                        isDirty={scenarioMethods.formState.isDirty || true}
                                        isSubmitting={isSaving}
                                        sx={{ mt: 0 }}
                                    />
                                </Box>
                            </>
                        )}
                            </AccordionDetails>
                        </Accordion>
                    </Paper>
                </FormProvider>
            ) : isTaskSelected ? (
                <EditableElementPanel
                    title={selectedElement.name || selectedElement.id}
                    subtitle="Параметры задачи процесса"
                >
                    <TaskForm
                        key={selectedElement.id}
                        initialValues={formDataStore.current.tasks.get(selectedElement.id) ?? {
                            id: selectedElement.id,
                            name: selectedElement.name,
                            resources: [],
                            deviation: undefined,
                            meanValue: undefined,
                            distributionType: 'Constant',
                            fixedCost: undefined,
                            costCurrency: 'EUR',
                            costThreshold: undefined,
                            costThresholdCurrency: 'EUR',
                            durationThreshold: undefined,
                            durationThresholdUnit: 'MIN',
                        }}
                        onChange={(values) => {
                            formDataStore.current.tasks.set(selectedElement.id, {
                                ...values,
                                id: values.id ?? selectedElement.id,
                                name: values.name ?? selectedElement.name,
                            });
                        }}
                        onSubmit={handleTaskSubmit}
                        resourceOptions={resourceOptions}
                        calendarOptions={calendarOptions}
                    />
                </EditableElementPanel>
            ) : isResourceSelected ? (
                <EditableElementPanel
                    title={selectedElement.name || selectedElement.id}
                    subtitle="Параметры ресурса и рабочего календаря"
                >
                    <ResourceForm
                        key={selectedElement.id}
                        initialValues={formDataStore.current.resources.get(selectedElement.id) ?? {
                            elementId: selectedElement.id,
                            name: selectedElement.name,
                            description: '',
                            quantity: 1,
                            costPerHour: undefined,
                            workingCalendar: '',
                        }}
                        onChange={(values) => {
                            formDataStore.current.resources.set(selectedElement.id, {
                                ...values,
                                elementId: values.elementId || selectedElement.id,
                                name: values.name || selectedElement.name,
                            });
                        }}
                        onSubmit={handleResourceSubmit}
                        calendarOptions={calendarOptions}
                    />
                </EditableElementPanel>
            ) : isGatewaySelected ? (
                <EditableElementPanel
                    title={selectedElement.name || selectedElement.id}
                    subtitle="Параметры исходящих потоков шлюза"
                >
                    <GatewayForm
                        key={selectedElement.id}
                        initialValues={getGatewayInitialValues()}
                        onChange={(values) => {
                            const mergedValues = mergeGatewayFlowMetadata(values);
                            formDataStore.current.gateways.set(selectedElement.id, {
                                ...mergedValues,
                                elementId: mergedValues.elementId ?? selectedElement.id,
                                name: mergedValues.name ?? selectedElement.name,
                            });
                        }}
                        onSubmit={handleGatewaySubmit}
                    />
                </EditableElementPanel>
            ) : isCalendarSelected ? (
                <EditableElementPanel
                    title={selectedElement.name || selectedElement.id}
                    subtitle="Настройки рабочего календаря"
                >
                    <CalendarForm
                        key={selectedElement.id}
                        initialValues={formDataStore.current.calendars.get(selectedElement.id) ?? {
                            id: selectedElement.id,
                            elementId: selectedElement.id,
                            name: selectedElement.name,
                            isDefault: selectedElement.id === 'DEFAULT_TIMETABLE',
                            workingHours: {},
                            exceptions: [],
                        }}
                        onChange={(values) => {
                            formDataStore.current.calendars.set(selectedElement.id, {
                                ...values,
                                id: values.id ?? selectedElement.id,
                                elementId: values.elementId ?? selectedElement.id,
                                name: values.name ?? selectedElement.name,
                                isDefault: values.isDefault ?? selectedElement.id === 'DEFAULT_TIMETABLE',
                            });
                        }}
                        onSubmit={handleCalendarSubmit}
                    />
                </EditableElementPanel>
            ) : (
                <FileInfoCard file={file} />
            )}

            {simulationResult && <SimulationAnalyticsPanel result={simulationResult} />}

            <Snackbar
                open={snackbar.open}
                autoHideDuration={4000}
                onClose={handleCloseSnackbar}
                anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
            >
                <Alert
                    onClose={handleCloseSnackbar}
                    severity={snackbar.severity}
                    variant="filled"
                    sx={{ width: '100%' }}
                >
                    {snackbar.message}
                </Alert>
            </Snackbar>
        </Box>
    );
});
