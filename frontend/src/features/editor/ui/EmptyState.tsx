import { ListItem, ListItemText } from '@mui/material';

interface EmptyStateProps {
    hasSearch: boolean;
    hasElements : boolean;
}

export const EmptyState = ({ hasSearch, hasElements }: EmptyStateProps) => (
    <ListItem>
        <ListItemText
            primary={hasSearch ? "Ничего не найдено" : "Нет элементов"}
            secondary={hasSearch ? "Попробуйте изменить запрос" : hasElements ? "Нет подходящих элементов" : "Загрузите BPMN файл для отображения структуры."}
sx={{ textAlign: 'center', fontStyle: 'italic', color: 'text.secondary', py: 2 }}
/>
</ListItem>
);