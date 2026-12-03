import { Box, Paper, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography } from '@mui/material';

import { HourCell } from '@/features/editor/ui/forms/components/HourCell';
import { DAYS, HOURS } from '@/features/editor/ui/forms/shared/constants';

interface WorkingHoursSectionProps {
    isHourSelected: (day: string, hour: number) => boolean;
    toggleHour: (day: string, hour: number) => void;
    isDragging: boolean;
    handleDragStart: (day: string, hour: number) => void;
    handleDragEnter: (day: string, hour: number) => void;
    handleDragEnd: () => void;
    totalWorkingHours: number;
}

export const WorkingHoursSection = ({
    isHourSelected,
    toggleHour,
    isDragging,
    handleDragStart,
    handleDragEnter,
    handleDragEnd,
    totalWorkingHours,
}: WorkingHoursSectionProps) => (
    <Box
        onMouseLeave={handleDragEnd}
        onContextMenu={(e) => { e.preventDefault(); }}
        sx={{ userSelect: 'none' }}
    >
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 1 }}>
            <Typography variant="subtitle2" fontWeight="bold">
                Выделите рабочие часы:
            </Typography>
            <Typography variant="caption" color="text.secondary">
                Всего: {totalWorkingHours} ч/неделю
            </Typography>
        </Box>

        <TableContainer
            component={Paper}
            variant="outlined"
            sx={{
                maxHeight: 400,
                overflow: 'auto',
                '& table': { minWidth: 650 },
            }}
        >
            <Table stickyHeader>
                <TableHead>
                    <TableRow>
                        <TableCell
                            sx={{
                                fontWeight: 'bold',
                                width: 60,
                                position: 'sticky',
                                left: 0,
                                bgcolor: 'background.paper',
                                zIndex: 1,
                            }}
                        >
                            День
                        </TableCell>
                        {HOURS.map((hour) => (
                            <TableCell
                                key={hour}
                                align="center"
                                sx={{ p: 0.5, width: 32, fontSize: '0.75rem', bgcolor: 'grey.100' }}
                            >
                                {hour}
                            </TableCell>
                        ))}
                    </TableRow>
                </TableHead>
                <TableBody>
                    {DAYS.map((day) => (
                        <TableRow key={day.code}>
                            <TableCell
                                sx={{
                                    fontWeight: 'bold',
                                    fontSize: '0.875rem',
                                    position: 'sticky',
                                    left: 0,
                                    bgcolor: 'background.paper',
                                    zIndex: 1,
                                }}
                            >
                                {day.code}
                            </TableCell>
                            {HOURS.map((hour) => (
                                <TableCell key={hour} align="center" sx={{ p: 0.5 }}>
                                    <HourCell
                                        day={day.code}
                                        hour={hour}
                                        isSelected={isHourSelected(day.code, hour)}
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
                    ))}
                </TableBody>
            </Table>
        </TableContainer>
    </Box>
);
