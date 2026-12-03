import { MenuItem, Stack } from '@mui/material';
import { useEffect } from 'react';
import { FormProvider } from 'react-hook-form';

import { useResourceForm } from '../hooks/useResourceForm';
import type { ResourceFormValues } from '../types/resource';

import { FormActions } from '@/features/editor/ui/forms/shared/FormActions';
import { FormSelect } from '@/features/editor/ui/forms/shared/FormSelect';
import { FormTextField } from '@/features/editor/ui/forms/shared/FormTextField';

interface ResourceFormProps {
    initialValues?: Partial<ResourceFormValues>;
    onSubmit: (values: ResourceFormValues) => void;
    onChange?: (values: ResourceFormValues) => void;
    calendarOptions?: string[];
}

export const ResourceForm = ({
    initialValues,
    onSubmit,
    onChange,
    calendarOptions = [],
}: ResourceFormProps) => {
    const {
        methods,
        handleReset,
        handleSubmit,
        isValid,
        isDirty,
    } = useResourceForm({ initialValues, onSubmit });

    useEffect(() => {
        if (!onChange) {
            return undefined;
        }
        const subscription = methods.watch((values) => {
            onChange(values as ResourceFormValues);
        });
        return () => subscription.unsubscribe();
    }, [methods, onChange]);

    return (
        <FormProvider {...methods}>
            <form onSubmit={handleSubmit}>
                <Stack spacing={2.5} sx={{ width: '100%', minWidth: 0 }}>
                    <FormTextField
                        name="name"
                        label="Имя ресурса"
                        size="medium"
                        required
                    />

                    <FormTextField
                        name="description"
                        label="Описание"
                        size="medium"
                        multiline
                        rows={3}
                    />

                    <FormTextField
                        name="quantity"
                        label="Количество единиц"
                        type="number"
                        size="medium"
                        required
                        inputProps={{ step: 1 }}
                    />

                    <FormTextField
                        name="costPerHour"
                        label="Стоимость в час"
                        type="number"
                        size="medium"
                    />

                    <FormSelect
                        name="workingCalendar"
                        label="Рабочий календарь"
                        defaultValue=""
                        size="medium"
                    >
                        <MenuItem value="" disabled>
                            <em>Выберите календарь</em>
                        </MenuItem>
                        {calendarOptions.map((option) => (
                            <MenuItem key={option} value={option}>
                                {option}
                            </MenuItem>
                        ))}
                    </FormSelect>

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
