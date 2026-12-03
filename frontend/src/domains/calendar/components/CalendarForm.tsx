import { zodResolver } from '@hookform/resolvers/zod';
import { Box, IconButton, MenuItem, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, TextField, Typography } from '@mui/material';
import { Plus as AddIcon, Trash2 as DeleteIcon } from 'lucide-react';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { Controller, FormProvider, useForm, type UseFormReturn } from 'react-hook-form';


import { HourCell } from '../../../features/editor/ui/forms/components/HourCell';
import { useDragSelection } from '../../../features/editor/ui/forms/hooks/useDragSelection';
import { useFormActions } from '../../../features/editor/ui/forms/hooks/useFormActions';
import { useWorkingHours } from '../../../features/editor/ui/forms/hooks/useWorkingHours';
import { CALENDAR_FORM_DEFAULTS, EXCEPTION_TYPES, HOURS } from '../../../features/editor/ui/forms/shared/constants';
import { FormActions } from '../../../features/editor/ui/forms/shared/FormActions';
import { calendarSchema } from '../schemas/calendarSchema';
import type { CalendarFormValues } from '../types/calendar';

interface CalendarFormProps {
    initialValues?: CalendarFormValues;
    onSubmit: (values: CalendarFormValues) => void;
    onChange?: (values: CalendarFormValues) => void;
}

interface CalendarNameFieldProps {
    methods: UseFormReturn<CalendarFormValues>;
}

const DAY_CODES = ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'];

const DAYS = [
    { code: 'Пн', label: 'Понедельник' },
    { code: 'Вт', label: 'Вторник' },
    { code: 'Ср', label: 'Среда' },
    { code: 'Чт', label: 'Четверг' },
    { code: 'Пт', label: 'Пятница' },
    { code: 'Сб', label: 'Суббота' },
    { code: 'Вс', label: 'Воскресенье' },
];

const EXCEPTION_TYPE_LABELS = {
    FULL_DAY_OFF: 'Полный выходной',
    SHORTENED_DAY: 'Сокращённый день',
} as const;

const CalendarNameField = ({ methods }: CalendarNameFieldProps) => (
    <TextField
        {...methods.register('name')}
        label="Имя календаря"
        fullWidth
        size="medium"
        error={!!methods.formState.errors.name}
        helperText={methods.formState.errors.name?.message}
        sx={{ minHeight: 72 }}
    />
);

interface WorkingHoursGridProps {
    isHourSelected: (day: string, hour: number) => boolean;
    toggleHour: (day: string, hour: number) => void;
    isDragging: boolean;
    handleDragStart: (day: string, hour: number) => void;
    handleDragEnter: (day: string, hour: number) => void;
    handleDragEnd: () => void;
}

const WorkingHoursGrid = ({
    isHourSelected,
    toggleHour,
    isDragging,
    handleDragStart,
    handleDragEnter,
    handleDragEnd,
}: WorkingHoursGridProps) => (
    <Box
        onMouseLeave={handleDragEnd}
        onContextMenu={(event) => { event.preventDefault(); }}
        sx={{ userSelect: 'none', minWidth: 0 }}
    >
        <Typography variant="subtitle1" fontWeight={800} gutterBottom>
            Рабочие часы
        </Typography>
        <TableContainer
            component={Paper}
            variant="outlined"
            sx={{
                maxHeight: 430,
                overflow: 'auto',
                borderRadius: 2,
                '& table': {
                    minWidth: 860,
                },
            }}
        >
            <Table stickyHeader size="small">
                <TableHead>
                    <TableRow>
                        <TableCell
                            sx={{
                                fontWeight: 800,
                                width: 64,
                                position: 'sticky',
                                left: 0,
                                bgcolor: 'background.paper',
                                zIndex: 2,
                            }}
                        >
                            День
                        </TableCell>
                        {HOURS.map((hour) => (
                            <TableCell
                                key={hour}
                                align="center"
                                sx={{
                                    p: 0.5,
                                    width: 34,
                                    fontSize: '0.75rem',
                                    bgcolor: 'action.hover',
                                }}
                            >
                                {hour}
                            </TableCell>
                        ))}
                    </TableRow>
                </TableHead>
                <TableBody>
                    {DAYS.map((day, dayIndex) => {
                        const dayCode = DAY_CODES[dayIndex] ?? day.code;
                        return (
                        <TableRow key={dayCode}>
                            <TableCell
                                title={day.label}
                                sx={{
                                    fontWeight: 800,
                                    fontSize: '0.875rem',
                                    position: 'sticky',
                                    left: 0,
                                    bgcolor: 'background.paper',
                                    zIndex: 1,
                                }}
                            >
                                {dayCode}
                            </TableCell>
                            {HOURS.map((hour) => (
                                <TableCell
                                    key={hour}
                                    align="center"
                                    sx={{ p: 0.5 }}
                                >
                                    <HourCell
                                        day={dayCode}
                                        hour={hour}
                                        isSelected={isHourSelected(dayCode, hour)}
                                        isDragging={isDragging}
                                        onToggle={(d, h) => {
                                            handleDragStart(d, h);
                                            toggleHour(d, h);
                                        }}
                                        onDragEnter={handleDragEnter}
                                    />
                                </TableCell>
                            ))}
                        </TableRow>
                    )})}
                </TableBody>
            </Table>
        </TableContainer>
    </Box>
);

interface ExceptionDateSelectorProps {
    selectedDate: string;
    setSelectedDate: (date: string) => void;
    onAdd: () => void;
}

const ExceptionDateSelector = ({
    selectedDate,
    setSelectedDate,
    onAdd,
}: ExceptionDateSelectorProps) => (
    <Box sx={{ display: 'flex', gap: 1.5, mb: 2, alignItems: 'center', flexWrap: 'wrap' }}>
        <Typography variant="body2" fontWeight={700}>Дата исключения</Typography>
        <TextField
            type="date"
            value={selectedDate}
            onChange={(event) => { setSelectedDate(event.target.value); }}
            size="small"
            sx={{ width: 190 }}
            inputProps={{
                min: new Date().toISOString().split('T')[0],
            }}
        />
        <IconButton
            onClick={onAdd}
            disabled={!selectedDate}
            color="primary"
            size="small"
            title="Добавить исключение"
        >
            <AddIcon size={20} />
        </IconButton>
    </Box>
);

interface ExceptionsTableProps {
    exceptions: CalendarFormValues['exceptions'];
    methods: UseFormReturn<CalendarFormValues>;
    remove: (index: number) => void;
}

const formatDateForDisplay = (dateStr: string): string => {
    try {
        if (!dateStr) return '-';
        const [day, month, year] = dateStr.split('.');
        const date = new Date(`${year}-${month}-${day}`);
        return Number.isNaN(date.getTime()) ? dateStr : date.toLocaleDateString('ru-RU');
    } catch {
        return dateStr;
    }
};

const ExceptionsTable = ({ exceptions, methods, remove }: ExceptionsTableProps) => (
    <TableContainer component={Paper} variant="outlined" sx={{ borderRadius: 2 }}>
        <Table size="small">
            <TableHead>
                <TableRow sx={{ bgcolor: 'action.hover' }}>
                    <TableCell sx={{ fontWeight: 800 }}>Дата</TableCell>
                    <TableCell sx={{ fontWeight: 800 }}>Тип исключения</TableCell>
                    <TableCell sx={{ fontWeight: 800, width: 120 }}>Действия</TableCell>
                </TableRow>
            </TableHead>
            <TableBody>
                {exceptions.map((exception, index) => (
                    <TableRow key={`${exception.date}-${index}`}>
                        <TableCell>
                            {formatDateForDisplay(exception.date ?? '')}
                        </TableCell>
                        <TableCell>
                            <Controller
                                control={methods.control}
                                name={`exceptions.${index}.exceptionType`}
                                defaultValue={exception.exceptionType ?? 'FULL_DAY_OFF'}
                                render={({ field: controllerField }) => (
                                    <TextField
                                        {...controllerField}
                                        select
                                        size="small"
                                        fullWidth
                                        value={controllerField.value ?? 'FULL_DAY_OFF'}
                                        onChange={(event) => {
                                            controllerField.onChange(event.target.value);
                                            methods.setValue(`exceptions.${index}.exceptionType`, event.target.value as any, {
                                                shouldDirty: true,
                                                shouldValidate: true,
                                                shouldTouch: true,
                                            });
                                        }}
                                    >
                                        {EXCEPTION_TYPES.map((type) => (
                                            <MenuItem key={type.value} value={type.value}>
                                                {EXCEPTION_TYPE_LABELS[type.value as keyof typeof EXCEPTION_TYPE_LABELS] ?? type.label}
                                            </MenuItem>
                                        ))}
                                    </TextField>
                                )}
                            />
                        </TableCell>
                        <TableCell>
                            <IconButton
                                size="small"
                                color="error"
                                onClick={() => { remove(index); }}
                            >
                                <DeleteIcon size={18} />
                            </IconButton>
                        </TableCell>
                    </TableRow>
                ))}
                {exceptions.length === 0 && (
                    <TableRow>
                        <TableCell colSpan={3} align="center" sx={{ color: 'text.secondary', py: 3 }}>
                            Нет нерабочих дат
                        </TableCell>
                    </TableRow>
                )}
            </TableBody>
        </Table>
    </TableContainer>
);

export const CalendarForm = ({
    initialValues,
    onSubmit,
    onChange,
}: CalendarFormProps) => {
    const [selectedDate, setSelectedDate] = useState('');

    const defaultValues = useMemo(() => ({
        id: initialValues?.id,
        elementId: initialValues?.elementId,
        name: initialValues?.name ?? CALENDAR_FORM_DEFAULTS.name,
        isDefault: initialValues?.isDefault,
        workingHours: initialValues?.workingHours ?? CALENDAR_FORM_DEFAULTS.workingHours,
        exceptions: initialValues?.exceptions ?? CALENDAR_FORM_DEFAULTS.exceptions,
    }), [initialValues]);

    const methods = useForm<CalendarFormValues>({
        resolver: zodResolver(calendarSchema) as any,
        mode: 'onBlur',
        defaultValues,
    });

    const watchedExceptions = methods.watch('exceptions') ?? [];

    const handleCalendarSubmitWithMetadata = useCallback((values: CalendarFormValues) => {
        onSubmit({
            ...values,
            id: values.id ?? initialValues?.id,
            elementId: values.elementId ?? initialValues?.elementId,
            isDefault: values.isDefault ?? initialValues?.isDefault,
        });
    }, [initialValues?.elementId, initialValues?.id, initialValues?.isDefault, onSubmit]);

    useEffect(() => {
        if (!onChange) {
            return undefined;
        }
        const subscription = methods.watch((values) => {
            onChange({
                ...(values as CalendarFormValues),
                id: values.id ?? initialValues?.id,
                elementId: values.elementId ?? initialValues?.elementId,
                isDefault: values.isDefault ?? initialValues?.isDefault,
                name: values.name ?? initialValues?.name ?? '',
                workingHours: values.workingHours ?? {},
                exceptions: values.exceptions ?? [],
            });
        });
        return () => subscription.unsubscribe();
    }, [initialValues?.elementId, initialValues?.id, initialValues?.isDefault, initialValues?.name, methods, onChange]);

    const { handleReset, handleSubmit, isValid, isDirty } = useFormActions({
        methods,
        initialValues: defaultValues,
        onSubmit: handleCalendarSubmitWithMetadata,
    });

    const { isHourSelected, toggleHour, updateWorkingHoursRange } = useWorkingHours({ methods });

    const handleDragUpdate = useCallback((day: string, hour: number) => {
        const currentHours = methods.watch('workingHours')?.[day] ?? [];
        if (currentHours.length > 0) {
            const lastHour = currentHours[currentHours.length - 1];
            updateWorkingHoursRange(day, lastHour, hour);
        }
    }, [methods, updateWorkingHoursRange]);

    const { isDragging, handleDragStart, handleDragEnter, handleDragEnd } = useDragSelection({
        onDragUpdate: handleDragUpdate,
    });

    const handleAddException = useCallback(() => {
        if (!selectedDate) return;

        const [year, month, day] = selectedDate.split('-');
        const formattedDate = `${day}.${month}.${year}`;
        const currentExceptions = methods.getValues('exceptions') ?? [];
        const dateExists = currentExceptions.some((exception) => exception.date === formattedDate);
        if (!dateExists) {
            methods.setValue('exceptions', [
                ...currentExceptions,
                {
                    date: formattedDate,
                    exceptionType: 'FULL_DAY_OFF',
                },
            ], {
                shouldDirty: true,
                shouldValidate: true,
                shouldTouch: true,
            });
            void methods.trigger('exceptions');
            setSelectedDate('');
        }
    }, [selectedDate, methods]);

    const handleRemoveException = useCallback((index: number) => {
        const currentExceptions = methods.getValues('exceptions') ?? [];
        methods.setValue(
            'exceptions',
            currentExceptions.filter((_, currentIndex) => currentIndex !== index),
            {
                shouldDirty: true,
                shouldValidate: true,
                shouldTouch: true,
            },
        );
        void methods.trigger('exceptions');
    }, [methods]);

    return (
        <FormProvider {...methods}>
            <form onSubmit={handleSubmit}>
                <Stack spacing={3} sx={{ width: '100%', minWidth: 0 }}>
                    <CalendarNameField methods={methods} />

                    <WorkingHoursGrid
                        isHourSelected={isHourSelected}
                        toggleHour={toggleHour}
                        isDragging={isDragging}
                        handleDragStart={handleDragStart}
                        handleDragEnter={handleDragEnter}
                        handleDragEnd={handleDragEnd}
                    />

                    <Box>
                        <Typography variant="subtitle1" fontWeight={800} gutterBottom>
                            Нерабочие даты и праздники
                        </Typography>

                        <ExceptionDateSelector
                            selectedDate={selectedDate}
                            setSelectedDate={setSelectedDate}
                            onAdd={handleAddException}
                        />

                        <ExceptionsTable
                            exceptions={watchedExceptions}
                            methods={methods}
                            remove={handleRemoveException}
                        />
                    </Box>

                    <FormActions
                        onReset={handleReset}
                        onSubmit={handleSubmit}
                        isValid={isValid}
                        isDirty={isDirty}
                    />
                </Stack>
            </form>
        </FormProvider>
    );
};
