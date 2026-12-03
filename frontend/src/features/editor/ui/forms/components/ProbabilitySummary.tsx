import { Box, Typography } from '@mui/material';
import { memo } from 'react';

interface ProbabilitySummaryProps {
    sum: number;
    isValid: boolean;
    gatewayType?: 'XOR' | 'OR' | 'AND';
}

const ProbabilitySummaryComponent = ({ sum, isValid, gatewayType }: ProbabilitySummaryProps) => {
    const shouldShowValidation = gatewayType === 'XOR';

    return (
        <Box
            sx={{
                p: 2,
                bgcolor: !shouldShowValidation ? 'info.lighter' : (isValid ? 'success.lighter' : 'error.lighter'),
                borderRadius: 1,
                display: 'flex',
                alignItems: 'center',
                gap: 1,
            }}
        >
            <Typography
                variant="body2"
                fontWeight="bold"
                color={!shouldShowValidation ? 'info.main' : (isValid ? 'success.main' : 'error.main')}
            >
                Сумма вероятностей: {sum.toFixed(2)}
                {!shouldShowValidation && gatewayType === 'OR' && ' (для OR сумма не обязательна)'}
                {!shouldShowValidation && gatewayType === 'AND' && ' (для AND не применяется)'}
            </Typography>
            {shouldShowValidation && (
                <Typography color={isValid ? 'success.main' : 'error.main'} fontSize="20px">
                    {isValid ? '✓' : '✗'}
                </Typography>
            )}
        </Box>
    );
};

export const ProbabilitySummary = memo(ProbabilitySummaryComponent);