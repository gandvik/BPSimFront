export const ACCEPTED_FILE_TYPES = '.xml,.bpmn' as const;

export const EDITOR_LAYOUT_STYLES = {
    container: {
        height: '100vh',
        display: 'flex',
        flexDirection: 'column' as const,
        overflow: 'hidden',
    },
    mainContent: {
        flex: 1,
        overflow: 'hidden',
        display: 'flex',
        backgroundColor: 'background.default',
    },
    leftPanel: {
        minWidth: '200px',
        maxWidth: '500px',
        borderRight: '1px solid',
        borderColor: 'divider',
        overflow: 'auto',
        backgroundColor: 'background.paper',
        flexShrink: 0,
    },
    centerPanel: {
        flexGrow: 1,
        overflow: 'auto',
        backgroundColor: 'background.default',
        minWidth: '300px',
    },
} as const;
