import type { z } from 'zod';

import type { resourceSchema } from '../schemas/resourceSchemas';

export type ResourceFormValues = z.infer<typeof resourceSchema>;

export type Resource = ResourceFormValues;
