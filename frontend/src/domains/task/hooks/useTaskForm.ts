import { zodResolver } from '@hookform/resolvers/zod';
import { useMemo, useCallback } from 'react';
import { useForm } from 'react-hook-form';

import { TaskAggregate } from '../aggregate/TaskAggregate';
import { TaskResource } from '../aggregate/TaskResource';
import { taskSchema } from '../schemas/taskSchema';
import type { TaskFormValues } from '../types/task';
import { Cost } from '../valueObjects/Cost';
import { Distribution } from '../valueObjects/Distribution';

const TASK_FORM_DEFAULTS: TaskFormValues = {
    name: '',
    distributionType: 'Constant',
    meanValue: undefined,
    deviation: undefined,
    minValue: undefined,
    maxValue: undefined,
    modeValue: undefined,
    resources: [],
    fixedCost: 0,
};

interface UseTaskFormProps {
    initialValues?: Partial<TaskFormValues>;
    onSubmit: (task: TaskFormValues) => void;
}

export const useTaskForm = ({ initialValues, onSubmit }: UseTaskFormProps) => {
    const defaultValues = useMemo<TaskFormValues>(() => ({
        ...TASK_FORM_DEFAULTS,
        ...initialValues,
    }), [initialValues]);

    const methods = useForm<TaskFormValues>({
        resolver: zodResolver(taskSchema) as any,
        mode: 'onChange',
        defaultValues,
    });

    const toTaskAggregate = useCallback((values: TaskFormValues): TaskAggregate => {
        const distribution = new Distribution(
            values.distributionType,
            values.meanValue,
            values.deviation,
            values.minValue,
            values.maxValue,
            values.modeValue
        );

        const cost = new Cost(values.fixedCost || 0);

        const resources = (values.resources || []).map(r =>
            TaskResource.create(r.resourceId, r.units, r.timetable)
        );

        return new TaskAggregate(values.id || crypto.randomUUID(), values.name, distribution, cost, resources);
    }, []);

    const handleSubmit = methods.handleSubmit(async (values) => {
        const taskValues = values as TaskFormValues;
        const taskAggregate = toTaskAggregate(taskValues);
        onSubmit(taskValues);
    });

    return {
        methods,
        defaultValues,
        toTaskAggregate,
        handleSubmit,
    };
};
