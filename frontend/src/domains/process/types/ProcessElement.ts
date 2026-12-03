export type ProcessElementType = 'TASK' | 'GATEWAY' | 'EVENT' | 'CALENDAR' | 'RESOURCE';

const VALID_ELEMENT_TYPES: readonly ProcessElementType[] = ['TASK', 'GATEWAY', 'EVENT', 'CALENDAR', 'RESOURCE'] as const;

export class ProcessElement {
    constructor(
        public readonly id: string,
        public readonly name: string,
        public readonly type: ProcessElementType,
        public readonly valid = false,
        public readonly modified = false
    ) {
        if (!id.trim()) {
            throw new Error('ProcessElement id cannot be empty');
        }
        if (!name.trim()) {
            throw new Error('ProcessElement name cannot be empty');
        }
        if (!VALID_ELEMENT_TYPES.includes(type)) {
            throw new Error(`Invalid ProcessElement type: ${type}`);
        }
    }

    isValid(): boolean {
        return this.valid;
    }

    isModified(): boolean {
        return this.modified;
    }

    markAsModified(): ProcessElement {
        if (this.modified) return this;
        return new ProcessElement(this.id, this.name, this.type, this.valid, true);
    }

    markAsValid(): ProcessElement {
        if (this.valid) return this;
        return new ProcessElement(this.id, this.name, this.type, true, this.modified);
    }

    markAsInvalid(): ProcessElement {
        if (!this.valid) return this;
        return new ProcessElement(this.id, this.name, this.type, false, this.modified);
    }

    withName(name: string): ProcessElement {
        if (name === this.name) return this;
        return new ProcessElement(this.id, name, this.type, this.valid, true);
    }

    equals(other: ProcessElement): boolean {
        return this.id === other.id && this.type === other.type;
    }

    toJSON() {
        return {
            id: this.id,
            name: this.name,
            type: this.type,
            valid: this.valid,
            modified: this.modified,
        };
    }

    static create(id: string, name: string, type: ProcessElementType): ProcessElement {
        return new ProcessElement(id, name, type, false, false);
    }
}
