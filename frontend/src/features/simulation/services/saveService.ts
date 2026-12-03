import axios, { AxiosError } from 'axios';

import type { CalendarFormValues } from '@/domains/calendar/types/calendar';
import type { GatewayFormValues } from '@/domains/gateway/types/gateway';
import type { ResourceFormValues } from '@/domains/resource/types/resource';
import type { ScenarioFormValues } from '@/domains/scenario/types/scenario';
import type { TaskFormValues } from '@/domains/task/types/task';
import { API_ENDPOINTS } from '@/shared/config/api';

export interface CalendarTimeSegmentDto {
  startTime: string;
  duration: string;
  weekDays: string[];
}

export interface TransformedCalendarDto {
  elementId: string;
  name: string;
  isDefault: boolean;
  timeSegments: CalendarTimeSegmentDto[];
  holidays?: Array<{
    date: string;
    type: string;
    hours?: number;
  }>;
}

const DAYS_MAP: Record<string, string> = {
  MON: 'MONDAY',
  TUE: 'TUESDAY',
  WED: 'WEDNESDAY',
  THU: 'THURSDAY',
  FRI: 'FRIDAY',
  SAT: 'SATURDAY',
  SUN: 'SUNDAY',
};

export const transformCalendarsForBackend = (calendars: CalendarFormValues[]): TransformedCalendarDto[] => {
  if (!calendars) return [];

  return calendars.map((calendar) => {
    const dayRanges: Record<string, { start: number; end: number }> = {};

    Object.entries(calendar.workingHours ?? {}).forEach(([day, hours]) => {
      if (!hours || hours.length === 0) return;

      const sorted = [...hours].sort((a, b) => a - b);
      const startHour = sorted[0];
      const endHour = sorted[sorted.length - 1] + 1;

      dayRanges[day] = { start: startHour, end: endHour };
    });

    const scheduleGroups: Record<string, string[]> = {};

    Object.entries(dayRanges).forEach(([day, range]) => {
      const key = `${range.start}-${range.end}`;
      if (!scheduleGroups[key]) {
        scheduleGroups[key] = [];
      }
      scheduleGroups[key].push(DAYS_MAP[day] || day);
    });

    const timeSegments: CalendarTimeSegmentDto[] = Object.entries(scheduleGroups).map(([key, days]) => {
      const [startStr, endStr] = key.split('-');
      const startHour = parseInt(startStr, 10);
      const endHour = parseInt(endStr, 10);
      const durationHours = endHour - startHour;

      return {
        startTime: `${startHour.toString().padStart(2, '0')}:00`,
        duration: `PT${durationHours}H`,
        weekDays: days
      };
    });

    return {
      elementId: String(calendar.elementId || calendar.id || calendar.name || `Cal_${Date.now()}`),
      name: calendar.name,
      isDefault: calendar.isDefault || false,
      timeSegments: timeSegments,
      holidays: (calendar.exceptions ?? []).map((exception) => ({
        date: normalizeDateForBackend(exception.date),
        type: exception.exceptionType,
        hours: exception.hours,
      })),
    };
  });
};

const normalizeDateForBackend = (value: string): string => {
  const match = /^(\d{2})\.(\d{2})\.(\d{4})$/.exec(value);
  if (!match) return value;
  const [, day, month, year] = match;
  return `${year}-${month}-${day}`;
};

export interface SavePayload {
  fileName?: string;
  processName?: string;
  scenarioName?: string;
  bpmnXml?: string;
  scenario?: ScenarioFormValues;
  tasks?: unknown[];
  resources?: unknown[];
  gateways?: unknown[];
  calendars?: CalendarFormValues[];
}

export interface SaveResponse {
  scenarioId: string;
  scenarioName: string;
  processId: string;
  processName: string;
  createdAt: string;
}

export interface ScenarioConfigResponse {
  scenario: ScenarioFormValues;
  tasks?: TaskFormValues[];
  resources?: ResourceFormValues[];
  gateways?: GatewayFormValues[];
  calendars?: CalendarFormValues[];
  bpmnXml?: string;
}

export const saveSimulationData = async (payload: SavePayload): Promise<SaveResponse> => {
  try {

    const backendPayload = {
      ...payload,
      scenario: {
        runCount: payload.scenario?.runCount ?? 1,
        randomSeed: payload.scenario?.randomSeed,
        warmupPeriod: payload.scenario?.warmupPeriod ?? 0,
        duration: payload.scenario?.duration ?? 24,
        timeUnit: payload.scenario?.timeUnit?.toUpperCase() ?? 'HOURS',
        resultFrequency: payload.scenario?.resultFrequency ?? 1,
        cumulativeResults: payload.scenario?.cumulativeResults ?? true,
        tracing: payload.scenario?.tracing ?? false,
        tracingFormat: payload.scenario?.tracingFormat ?? 'CSV',
        baseCurrency: payload.scenario?.baseCurrency ?? 'USD',
      },
      calendars: payload.calendars ? transformCalendarsForBackend(payload.calendars) : undefined,
    };


    const response = await axios.post<SaveResponse>(API_ENDPOINTS.SAVE_FROM_FRONTEND, backendPayload);
    return response.data;
  } catch (error) {
    if (error instanceof AxiosError) {
      console.error('Backend validation error:', error.response?.data);
      console.error('Error status:', error.response?.status);
      console.error('Error details:', JSON.stringify(error.response?.data, null, 2));
      const data = error.response?.data as { message?: string; detailedMessage?: string };
      throw new Error(data.detailedMessage || data.message || 'Failed to save simulation data');
    }
    throw error;
  }
};

export const updateScenarioConfig = async (
  scenarioId: string,
  payload: SavePayload
): Promise<SaveResponse> => {
  try {
    const backendPayload = {
      ...payload,
      scenario: {
        runCount: payload.scenario?.runCount ?? 1,
        randomSeed: payload.scenario?.randomSeed,
        warmupPeriod: payload.scenario?.warmupPeriod ?? 0,
        duration: payload.scenario?.duration ?? 24,
        timeUnit: payload.scenario?.timeUnit?.toUpperCase() ?? 'HOURS',
        resultFrequency: payload.scenario?.resultFrequency ?? 1,
        cumulativeResults: payload.scenario?.cumulativeResults ?? true,
        tracing: payload.scenario?.tracing ?? false,
        tracingFormat: payload.scenario?.tracingFormat ?? 'CSV',
        baseCurrency: payload.scenario?.baseCurrency ?? 'USD',
      },
      calendars: payload.calendars ? transformCalendarsForBackend(payload.calendars) : undefined,
    };

    const response = await axios.patch<SaveResponse>(
      API_ENDPOINTS.UPDATE_SCENARIO_CONFIG(scenarioId),
      backendPayload
    );
    return response.data;
  } catch (error) {
    if (error instanceof AxiosError) {
      const data = error.response?.data as { message?: string };
      throw new Error(data.message || 'Failed to update scenario configuration');
    }
    throw error;
  }
};

export const loadScenarioConfig = async (scenarioId: string): Promise<ScenarioConfigResponse> => {
  try {
    const response = await axios.get<ScenarioConfigResponse>(API_ENDPOINTS.GET_SCENARIO_CONFIG(scenarioId));
    return response.data;
  } catch (error) {
    if (axios.isAxiosError(error)) {
      throw new Error(`Failed to load scenario: ${error.response?.data?.message || error.message}`);
    }
    throw error;
  }
};
