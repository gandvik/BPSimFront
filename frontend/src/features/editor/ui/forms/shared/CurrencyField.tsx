import { Box, MenuItem} from '@mui/material';

import {FormSelect} from "./FormSelect.tsx";
import {FormTextField} from "./FormTextField.tsx";

interface CurrencyFieldProps {
    name: string;
    label: string;
    currencyName: string;
    type?: 'number' | 'text';
    currencies: { value: string; label: string }[];
    currencyWidth?: number;
}

export const CurrencyField = ({
    name,
    label,
    currencyName,
    type = 'number',
    currencies,
    currencyWidth = 70,
}: CurrencyFieldProps) => {
    return (
        <Box sx={{ display: 'flex', gap: 1, alignItems: 'flex-start' }}>
            <Box sx={{ flex: 1, minWidth: 0 }}>
                <FormTextField
                    name={name}
                    label={label}
                    type={type}
                    size="small"
                />
            </Box>
            <FormSelect
                name={currencyName}
                size="small"
                sx={{ width: currencyWidth, minWidth: currencyWidth }}
            >
                {currencies.map((currency) => (
                    <MenuItem key={currency.value} value={currency.value}>
                        {currency.label}
                    </MenuItem>
                ))}
            </FormSelect>
        </Box>
    );
};
