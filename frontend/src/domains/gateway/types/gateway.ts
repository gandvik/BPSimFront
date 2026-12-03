// domains/gateway/types/gateway.ts
import type { z } from 'zod';

import type { gatewaySchema, flowParameterSchema, gatewaySchemaWithContext, GatewayType } from '../schemas/gatewaySchema';

export type FlowParameter = z.infer<typeof flowParameterSchema>;
export type GatewayFormValues = z.infer<typeof gatewaySchema>;
export type { GatewayType };
export type GatewayFormValuesWithContext = z.infer<ReturnType<typeof gatewaySchemaWithContext>>;
