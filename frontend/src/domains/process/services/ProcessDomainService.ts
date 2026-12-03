import { BpmnElement } from '../types/BpmnElement';
import { ProcessElement } from '../types/ProcessElement';

export class ProcessDomainService {
    static validateElement(element: BpmnElement): boolean {
        return Boolean(element.id?.trim()) && Boolean(element.name?.trim());
    }

    static validateElements(elements: readonly BpmnElement[]): { valid: BpmnElement[]; invalid: BpmnElement[] } {
        const valid: BpmnElement[] = [];
        const invalid: BpmnElement[] = [];

        for (const element of elements) {
            if (this.validateElement(element)) {
                valid.push(element);
            } else {
                invalid.push(element);
            }
        }

        return { valid, invalid };
    }

    static transformBpmnToProcess(elements: readonly BpmnElement[]): ProcessElement[] {
        return elements.map(element => {
            const processElement = ProcessElement.create(
                element.id,
                element.name,
                element.toProcessElementType()
            );

            const isValid = this.validateElement(element);
            return isValid ? processElement.markAsValid() : processElement;
        });
    }

    static findDuplicates(elements: readonly BpmnElement[]): string[] {
        const seen = new Set<string>();
        const duplicates = new Set<string>();

        for (const element of elements) {
            if (seen.has(element.id)) {
                duplicates.add(element.id);
            } else {
                seen.add(element.id);
            }
        }

        return [...duplicates];
    }

    static hasDuplicates(elements: readonly BpmnElement[]): boolean {
        const ids = elements.map(el => el.id);
        return new Set(ids).size !== ids.length;
    }

    static groupByType(elements: readonly BpmnElement[]): Record<string, BpmnElement[]> {
        return elements.reduce<Record<string, BpmnElement[]>>((groups, element) => {
            const type = element.type;
            if (!groups[type]) {
                groups[type] = [];
            }
            groups[type].push(element);
            return groups;
        }, {});
    }
}
