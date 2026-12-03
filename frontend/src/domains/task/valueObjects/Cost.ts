export class Cost {
    constructor(
        public readonly fixedCost: number,
        public readonly variableCost = 0
    ) {
        if (fixedCost < 0) {
            throw new Error('Fixed cost cannot be negative');
        }
        if (variableCost < 0) {
            throw new Error('Variable cost cannot be negative');
        }
    }

    getTotalCost(): number {
        return this.fixedCost + this.variableCost;
    }

    withFixedCost(fixedCost: number): Cost {
        return new Cost(fixedCost, this.variableCost);
    }

    withVariableCost(variableCost: number): Cost {
        return new Cost(this.fixedCost, variableCost);
    }

    toJSON() {
        return {
            fixedCost: this.fixedCost,
            variableCost: this.variableCost,
            totalCost: this.getTotalCost(),
        };
    }

    static zero(): Cost {
        return new Cost(0, 0);
    }

    static fromTotal(totalCost: number): Cost {
        return new Cost(totalCost, 0);
    }
}
