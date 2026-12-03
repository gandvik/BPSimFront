import { TaskAggregate } from '../aggregate/TaskAggregate';

export interface ITaskRepository {
    save(task: TaskAggregate): Promise<void>;
    findById(id: string): Promise<TaskAggregate | null>;
    findAll(): Promise<TaskAggregate[]>;
    delete(id: string): Promise<void>;
}
