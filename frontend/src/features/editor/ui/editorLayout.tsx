import { Alert, Box, Snackbar } from '@mui/material';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';

import { CenterPanel } from './CenterPanel';
import { EditorHeader } from './EditorHeader';
import { LeftPanel } from './LeftPanel';

import { useThemeContext } from '@/app/providers/ThemeContext';
import { useElementManager } from '@/domains/process';
import type { BpmnElement } from '@/domains/process/types/BpmnElement';
import { useEditorActions, useEditorFileOperations } from '@/features/editor';
import { useSimulation } from '@/features/simulation/hooks/useSimulation';
import type { SaveResponse } from '@/features/simulation/services/saveService';
import { API_BASE_URL } from '@/shared/config/api';
import { ACCEPTED_FILE_TYPES, EDITOR_LAYOUT_STYLES } from '@/shared/constants/editorLayoutConstants';
import { RESIZER_STYLE } from '@/shared/constants/layoutConstants';
import { useResizableLogic } from '@/shared/hooks/useResizableLogic';

export const EditorLayout = () => {
    const { leftWidth, handleMouseDown } = useResizableLogic();
    const { mode, toggleTheme } = useThemeContext();
    const fileInputRef = useRef<HTMLInputElement>(null);
    const heatmapWindowRef = useRef<Window | null>(null);

    const {
        file,
        fileContent,
        status,
        responseData,
        handleUploadClick,
        handleFileInputChange,
        handleFileSelect,
        snackbarMessage,
    } = useEditorFileOperations();

    const [snackbarOpen, setSnackbarOpen] = useState(false);
    const [localElements, setLocalElements] = useState<BpmnElement[]>([]);
    const [deletedElementIds, setDeletedElementIds] = useState<string[]>([]);
    const [lastFinishedJobId, setLastFinishedJobId] = useState<string | null>(null);
    const [exportSnackbar, setExportSnackbar] = useState<{ open: boolean; message: string; severity: 'error' | 'success' | 'info' }>({
        open: false,
        message: '',
        severity: 'error',
    });

    useEffect(() => {
        if (snackbarMessage) {
            setSnackbarOpen(true);
        }
    }, [snackbarMessage]);

    const allElements = useMemo(() => {
        const fileElements = responseData?.elements || [];
        const combined = [...fileElements, ...localElements];
        return combined.filter(elem => !deletedElementIds.includes(elem.id));
    }, [responseData?.elements, localElements, deletedElementIds]);

    const {
        selectedElementId,
        displayElements,
        selectedElement,
        isGlobalSettingsSelected,
        handleElementSelect,
        handleGlobalSettingsSelect,
        handleElementNameUpdate,
    } = useElementManager(allElements as any);

    const centerPanelRef = useRef<{
        handleSaveAll: () => Promise<SaveResponse | null | void>;
        getScenarioId: () => string | null;
        getScenarioName: () => string;
        handleAddNewElement: (type: 'RESOURCE' | 'CALENDAR', name: string) => void;
        handleDeleteElement: (elementId: string, type: 'RESOURCE' | 'CALENDAR') => void;
    } | null>(null);

    const { startSimulation, isRunning, simulationResult, error: simulationError } = useSimulation();

    const showSnackbar = useCallback((message: string, severity: 'error' | 'success' | 'info') => {
        setExportSnackbar({ open: true, message, severity });
    }, []);

    const handleCloseSnackbar = useCallback(() => {
        setSnackbarOpen(false);
    }, []);

    const handleSave = useCallback(async () => {
        await centerPanelRef.current?.handleSaveAll();
    }, []);

    useEffect(() => {
        setLastFinishedJobId(null);
        setLocalElements([]);
        setDeletedElementIds([]);
        handleGlobalSettingsSelect();
    }, [fileContent, responseData?.fileName, handleGlobalSettingsSelect]);

    const handleExport = useCallback(async () => {
        const scenarioId = centerPanelRef.current?.getScenarioId();
        const scenarioName = centerPanelRef.current?.getScenarioName() || '';

        if (!scenarioId) {
            showSnackbar('Сначала сохраните сценарий перед экспортом', 'error');
            return;
        }

        try {
            const { exportCombinedXml, downloadFile } = await import('@/features/simulation/services/exportService');
            const { content, filename } = await exportCombinedXml(scenarioId, scenarioName);
            downloadFile(content, filename);
            showSnackbar(`XML успешно экспортирован: ${filename}`, 'success');
        } catch (error: any) {
            console.error('Export failed:', error);
            showSnackbar(error.message || 'Не удалось экспортировать XML', 'error');
        }
    }, [showSnackbar]);

    const handleRun = useCallback(async () => {
        const saveResult = await centerPanelRef.current?.handleSaveAll();
        const scenarioId = saveResult && typeof saveResult === 'object' && 'scenarioId' in saveResult
            ? saveResult.scenarioId
            : centerPanelRef.current?.getScenarioId();

        if (!scenarioId) {
            showSnackbar('Сначала загрузите BPMN и сохраните сценарий', 'error');
            return;
        }

        try {
            showSnackbar('Запуск симуляции...', 'info');
            const result = await startSimulation(scenarioId);

            if (result.status === 'FINISHED') {
                setLastFinishedJobId(result.jobId);
                showSnackbar(result.resultMessage || 'Симуляция успешно завершена', 'success');
            } else if (result.status === 'FAILED') {
                setLastFinishedJobId(null);
                showSnackbar(result.errorMessage || 'Симуляция завершилась с ошибкой', 'error');
            }
        } catch (error: any) {
            console.error('Simulation failed:', error);
            setLastFinishedJobId(null);
            showSnackbar(error.message || 'Не удалось запустить симуляцию', 'error');
        }
    }, [showSnackbar, startSimulation]);

    const handleOpenHeatmap = useCallback(() => {
        if (!lastFinishedJobId) {
            showSnackbar('Сначала запустите симуляцию', 'error');
            return;
        }

        const params = new URLSearchParams({
            jobId: lastFinishedJobId,
            apiBase: API_BASE_URL,
        });
        const url = `/heatmap/index.html?${params.toString()}`;
        heatmapWindowRef.current = window.open(
            url,
            'LetiSimHeatmap',
            'popup=yes,width=1440,height=900,left=80,top=60,resizable=yes,scrollbars=yes',
        );
        heatmapWindowRef.current?.focus();
    }, [lastFinishedJobId, showSnackbar]);

    const { isSaving, isExporting } = useEditorActions({
        onSave: handleSave,
        onExport: handleExport,
        onRun: handleRun,
    });

    const handleAddElement = useCallback((type: 'RESOURCE' | 'CALENDAR', name: string) => {
        if (!centerPanelRef.current) return;

        centerPanelRef.current.handleAddNewElement(type, name);
        const processId = responseData?.elements?.[0]?.processId || '';
        const newElement = {
            id: `${type.toLowerCase()}_${Date.now()}`,
            name,
            type,
            processId,
            hasSimulationParams: false,
        } as BpmnElement;

        setLocalElements(prev => [...prev, newElement]);
        const typeName = type === 'RESOURCE' ? 'Ресурс' : 'Календарь';
        showSnackbar(`${typeName} "${name}" добавлен. Настройте параметры и нажмите "Сохранить все"`, 'success');
    }, [responseData, showSnackbar]);

    const handleDeleteElement = useCallback((elementId: string, type: 'RESOURCE' | 'CALENDAR') => {
        centerPanelRef.current?.handleDeleteElement(elementId, type);
        setDeletedElementIds(prev => [...prev, elementId]);
        setLocalElements(prev => prev.filter(elem => elem.id !== elementId));

        if (selectedElementId === elementId) {
            handleGlobalSettingsSelect();
        }

        const typeName = type === 'RESOURCE' ? 'Ресурс' : 'Календарь';
        showSnackbar(`${typeName} удалён`, 'success');
    }, [showSnackbar, selectedElementId, handleGlobalSettingsSelect]);

    useEffect(() => {
        if (simulationError) {
            showSnackbar(simulationError, 'error');
        }
    }, [simulationError, showSnackbar]);

    return (
        <Box sx={EDITOR_LAYOUT_STYLES.container}>
            <input
                ref={fileInputRef}
                type="file"
                accept={ACCEPTED_FILE_TYPES}
                style={{ display: 'none' }}
                onChange={handleFileInputChange}
            />

            <EditorHeader
                fileName={file?.name ?? 'Файл не загружен'}
                status={status}
                isValid={status !== 'error'}
                themeMode={mode}
                onToggleTheme={toggleTheme}
                onUpload={() => handleUploadClick(fileInputRef)}
                onExport={handleExport}
                onRun={handleRun}
                onHeatmap={handleOpenHeatmap}
                isSaving={isSaving}
                isExporting={isExporting}
                isRunning={isRunning}
            />

            <Box sx={EDITOR_LAYOUT_STYLES.mainContent}>
                <Box sx={{
                    ...EDITOR_LAYOUT_STYLES.leftPanel,
                    width: `${leftWidth}%`,
                }}>
                    <LeftPanel
                        elements={displayElements as any}
                        selectedElementId={selectedElementId}
                        onElementSelect={handleElementSelect}
                        onGlobalSettingsSelect={handleGlobalSettingsSelect}
                        onAddElement={handleAddElement}
                        onDeleteElement={handleDeleteElement}
                    />
                </Box>

                <Box onMouseDown={handleMouseDown(true)} sx={RESIZER_STYLE} />

                <Box sx={EDITOR_LAYOUT_STYLES.centerPanel}>
                    <CenterPanel
                        ref={centerPanelRef}
                        file={file}
                        fileContent={fileContent}
                        onFileSelect={handleFileSelect}
                        uploadStatus={status}
                        selectedElement={selectedElement}
                        isGlobalSettingsSelected={isGlobalSettingsSelected}
                        responseData={responseData}
                        onElementNameUpdate={handleElementNameUpdate}
                        onDeleteElement={handleDeleteElement}
                        deletedElementIds={deletedElementIds}
                        simulationResult={simulationResult}
                    />
                </Box>
            </Box>

            <Snackbar
                open={snackbarOpen}
                autoHideDuration={4000}
                onClose={handleCloseSnackbar}
                anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
            >
                <Alert
                    onClose={handleCloseSnackbar}
                    severity="error"
                    variant="filled"
                    sx={{ width: '100%' }}
                >
                    {snackbarMessage}
                </Alert>
            </Snackbar>

            <Snackbar
                open={exportSnackbar.open}
                autoHideDuration={4000}
                onClose={() => setExportSnackbar(prev => ({ ...prev, open: false }))}
                anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
            >
                <Alert
                    onClose={() => setExportSnackbar(prev => ({ ...prev, open: false }))}
                    severity={exportSnackbar.severity}
                    variant="filled"
                    sx={{ width: '100%' }}
                >
                    {exportSnackbar.message}
                </Alert>
            </Snackbar>
        </Box>
    );
};
