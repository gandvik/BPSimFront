import { IconButton, MenuItem, TableCell, TableRow } from '@mui/material';
import { Trash2 as DeleteIcon } from 'lucide-react';
import { memo } from 'react';

import { FormSelect } from '../shared/FormSelect.tsx';
import { FormTextField } from '../shared/FormTextField.tsx';

interface ResourceRowProps {
    resourceName: string;
    unitsFieldName: string;
    timetableFieldName: string;
    index: number;
    onRemove: (index: number) => void;
    calendarOptions: string[];
}

const ResourceRowComponent = ({
    resourceName,
    unitsFieldName,
    timetableFieldName,
    index,
    onRemove,
    calendarOptions,
}: ResourceRowProps) => {
    return (
        <TableRow>
            <TableCell>{resourceName}</TableCell>
            <TableCell>
                <FormTextField
                    name={unitsFieldName}
                    type="number"
                    size="small"
                />
            </TableCell>
            <TableCell>
                <FormSelect
                    name={timetableFieldName}
                    label=""
                >
                    {calendarOptions.map((cal) => (
                        <MenuItem key={cal} value={cal}>
                            {cal}
                        </MenuItem>
                    ))}
                </FormSelect>
            </TableCell>
            <TableCell>
                <IconButton
                    size="small"
                    color="error"
                    onClick={() => { onRemove(index); }}
                >
                    <DeleteIcon size={18} />
                </IconButton>
            </TableCell>
        </TableRow>
    );
};

export const ResourceRow = memo(ResourceRowComponent);
