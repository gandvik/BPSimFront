import { Box, IconButton, MenuItem, Paper, Stack, Table, TableBody,
    TableCell, TableContainer, TableHead, TableRow, Typography, TextField, Select } from '@mui/material';
import { Plus as AddIcon, Trash2 as DeleteIcon } from 'lucide-react';
import { useCallback, useEffect } from 'react';
import { Controller, FormProvider, useFormContext } from 'react-hook-form';

import { FormActions } from '../../../features/editor/ui/forms/shared/FormActions';
import { useTaskForm } from '../hooks/useTaskForm';
import type { TaskFormValues } from '../types/task';

interface TaskFormProps {
    initialValues?: TaskFormValues;
    onSubmit: (values: TaskFormValues) => void;
    onChange?: (values: TaskFormValues) => void;
    resourceOptions?: { id: string; name: string }[];
    calendarOptions?: string[];
    isSubmitting?: boolean;
}

const FormTextField = ({ name, label, ...props }: any) => {
    const { register, formState: { errors } } = useFormContext();
    const error = errors[name];

    return (
        <TextField
            {...register(name)}
            label={label}
            error={!!error}
            helperText={error?.message as string}
            fullWidth
            margin="normal"
            {...props}
        />
    );
};

const FormSelect = ({ name, label, children, ...props }: any) => {
    const { control, formState: { errors } } = useFormContext();
    const error = errors[name];

    return (
        <Controller
            name={name}
            control={control}
            defaultValue={props.defaultValue ?? ''}
            render={({ field }) => (
                <Select
                    {...field}
                    label={label}
                    error={!!error}
                    fullWidth
                    displayEmpty
                    value={field.value ?? props.defaultValue ?? ''}
                    onChange={(event) => {
                        field.onChange(event.target.value);
                    }}
                    {...props}
                >
                    {children}
                </Select>
            )}
        />
    );
};

const DistributionFields = () => {
    const distributionType = useFormContext().watch('distributionType');

    switch (distributionType) {
        case 'Constant':
            return (
                <Stack spacing={2}>
                    <FormTextField
                        name="meanValue"
                        label="Значение"
                        type="number"
                        inputProps={{ step: 'any' }}
                    />
                </Stack>
            );

        case 'Normal':
            return (
                <Stack spacing={2}>
                    <FormTextField
                        name="meanValue"
                        label="Среднее значение (mean)"
                        type="number"
                        inputProps={{ step: 'any' }}
                    />
                    <FormTextField
                        name="deviation"
                        label="Стандартное отклонение"
                        type="number"
                        inputProps={{ step: 'any' }}
                    />
                </Stack>
            );

        case 'Exponential':
            return (
                <Stack spacing={2}>
                    <FormTextField
                        name="meanValue"
                        label="Среднее значение (1/λ)"
                        type="number"
                        inputProps={{ step: 'any' }}
                    />
                </Stack>
            );

        default:
            return null;
    }
};

export const TaskForm = ({
    initialValues,
    onSubmit,
    onChange,
    resourceOptions = [],
    calendarOptions = [],
    isSubmitting = false,
}: TaskFormProps) => {
    const { methods, defaultValues, toTaskAggregate } = useTaskForm({ initialValues, onSubmit });

    const handleSubmit = methods.handleSubmit((values) => {
        const taskValues = values as TaskFormValues;
        const taskAggregate = toTaskAggregate(taskValues);
        onSubmit(taskValues);
    });

    const handleReset = () => { methods.reset(defaultValues); };
    const isValid = methods.formState.isValid;
    const isDirty = methods.formState.isDirty;

    const watchResources = methods.watch('resources') ?? [];
    const selectedResourceId = methods.watch('selectedResourceId');

    useEffect(() => {
        if (!onChange) {
            return undefined;
        }
        const subscription = methods.watch((values) => {
            onChange(values as TaskFormValues);
        });
        return () => subscription.unsubscribe();
    }, [methods, onChange]);

    const handleAddResource = useCallback(() => {
        if (selectedResourceId) {
            const currentResources = methods.getValues('resources') ?? [];
            methods.setValue('resources', [
                ...currentResources,
                {
                    resourceId: selectedResourceId,
                    units: 1,
                    timetable: calendarOptions[0] || '',
                },
            ], {
                shouldDirty: true,
                shouldValidate: true,
                shouldTouch: true,
            });
            methods.setValue('selectedResourceId', '', { shouldValidate: false, shouldDirty: false });
        }
    }, [calendarOptions, methods, selectedResourceId]);

    const handleRemoveResource = useCallback((index: number) => {
        methods.setValue(
            'resources',
            watchResources.filter((_, currentIndex) => currentIndex !== index),
            {
                shouldDirty: true,
                shouldValidate: true,
                shouldTouch: true,
            },
        );
    }, [methods, watchResources]);

    const getResourceName = (resourceId?: string) => {
        return resourceOptions.find((resource) => resource.id === resourceId)?.name || resourceId || '';
    };

    return (
        <FormProvider {...methods}>
            <form onSubmit={handleSubmit}>
                <Stack spacing={3} sx={{ width: '100%' }}>
                    <FormTextField name="name" label="Название" required />

                    <Box>
                        <Typography variant="subtitle2" fontWeight="bold" gutterBottom>
                            Ресурсы:
                        </Typography>
                        <Box sx={{ display: 'flex', gap: 1, mb: 2, alignItems: 'center' }}>
                            <FormSelect name="selectedResourceId" label="Выберите ресурс">
                                <MenuItem value="" disabled>
                                    <em>Выберите ресурс</em>
                                </MenuItem>
                                {resourceOptions.map((resource) => (
                                    <MenuItem key={resource.id} value={resource.id}>
                                        {resource.name}
                                    </MenuItem>
                                ))}
                            </FormSelect>
                            <IconButton
                                onClick={handleAddResource}
                                disabled={!selectedResourceId}
                                color="primary"
                                size="small"
                            >
                                <AddIcon size={20} />
                            </IconButton>
                        </Box>

                        <TableContainer
                            component={Paper}
                            variant="outlined"
                            sx={{
                                bgcolor: 'rgba(15, 23, 42, 0.92)',
                                borderColor: 'rgba(148, 163, 184, 0.28)',
                                overflow: 'hidden',
                            }}
                        >
                            <Table>
                                <TableHead>
                                    <TableRow sx={{ bgcolor: 'rgba(30, 41, 59, 0.95)' }}>
                                        <TableCell sx={{ fontWeight: 800, color: '#f8fafc' }}>Ресурс</TableCell>
                                        <TableCell sx={{ fontWeight: 800, color: '#f8fafc', width: 100 }}>Единиц</TableCell>
                                        <TableCell sx={{ fontWeight: 800, color: '#f8fafc' }}>График работы</TableCell>
                                        <TableCell sx={{ fontWeight: 800, color: '#f8fafc', width: 80 }}>Действия</TableCell>
                                    </TableRow>
                                </TableHead>
                                <TableBody>
                                    {watchResources.map((resource, index) => {
                                        const resourceName = getResourceName(watchResources?.[index]?.resourceId);
                                        return (
                                            <TableRow key={`${resource.resourceId}-${index}`}>
                                                <TableCell>{resourceName}</TableCell>
                                                <TableCell>
                                                    <FormTextField
                                                        name={`resources.${index}.units`}
                                                        type="number"
                                                        size="small"
                                                        inputProps={{ min: 1 }}
                                                    />
                                                </TableCell>
                                                <TableCell>
                                                    <FormSelect
                                                        name={`resources.${index}.timetable`}
                                                        size="small"
                                                        defaultValue=""
                                                    >
                                                        <MenuItem value="">
                                                            <em>Не выбрано</em>
                                                        </MenuItem>
                                                        {calendarOptions.map((calendar) => (
                                                            <MenuItem key={calendar} value={calendar}>{calendar}</MenuItem>
                                                        ))}
                                                    </FormSelect>
                                                </TableCell>
                                                <TableCell>
                                                    <IconButton
                                                        size="small"
                                                        color="error"
                                                        onClick={() => { handleRemoveResource(index); }}
                                                    >
                                                        <DeleteIcon size={18} />
                                                    </IconButton>
                                                </TableCell>
                                            </TableRow>
                                        );
                                    })}
                                    {watchResources.length === 0 && (
                                        <TableRow>
                                            <TableCell colSpan={4} align="center" sx={{ color: 'text.secondary' }}>
                                                Нет назначенных ресурсов
                                            </TableCell>
                                        </TableRow>
                                    )}
                                </TableBody>
                            </Table>
                        </TableContainer>
                    </Box>

                    <Box>
                        <Typography variant="subtitle2" fontWeight="bold" gutterBottom>
                            Время выполнения
                        </Typography>
                        <Stack spacing={2} sx={{ p: 2, border: '1px solid', borderColor: 'divider', borderRadius: 1 }}>
                            <FormTextField
                                name="distributionType"
                                label="Тип распределения"
                                select
                            >
                                <MenuItem value="Constant">Constant</MenuItem>
                                <MenuItem value="Normal">Normal</MenuItem>
                                <MenuItem value="Exponential">Exponential</MenuItem>
                            </FormTextField>

                            <DistributionFields />
                        </Stack>
                    </Box>

                    <Box>
                        <Typography variant="subtitle2" fontWeight="bold" gutterBottom>
                            Стоимость
                        </Typography>
                        <FormTextField name="fixedCost" label="Фиксированная стоимость" type="number" />
                    </Box>

                    <FormActions
                        onReset={handleReset}
                        onSubmit={handleSubmit}
                        isValid={isValid}
                        isDirty={isDirty}
                        isSubmitting={isSubmitting}
                    />
                </Stack>
            </form>
        </FormProvider>
    );
};
