export { TaskAggregate } from './aggregate/TaskAggregate';
export { TaskResource } from './aggregate/TaskResource';

export { Distribution } from './valueObjects/Distribution';
export type { DistributionType } from './valueObjects/Distribution';

export { Cost } from './valueObjects/Cost';

export type { TaskFormValues } from './types/task';

export { taskSchema, taskResourceSchema } from './schemas/taskSchema';

export { TaskCalculationService } from './services/TaskCalculationService';
export { TaskValidationService } from './services/TaskValidationService';

export { useTaskForm } from './hooks/useTaskForm';

export { TaskForm } from './components/TaskForm';

export type { ITaskRepository } from './repositories/ITaskRepository';
export { TaskRepositoryImpl } from './infrastructure/TaskRepositoryImpl';

export { CreateTaskUseCase } from './application/CreateTaskUseCase';
export type { CreateTaskCommand } from './application/CreateTaskUseCase';

export { UpdateTaskUseCase } from './application/UpdateTaskUseCase';
export type { UpdateTaskCommand } from './application/UpdateTaskUseCase';
