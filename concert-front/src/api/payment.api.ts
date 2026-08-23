import client from './client';
import type { ApiResponse } from '../types/common';
import type {
  PaymentPrepareResponse,
  PaymentConfirmRequest,
  PaymentResponse,
} from '../types/payment';

export const paymentApi = {
  prepare: (orderId: number) =>
    client.post<ApiResponse<PaymentPrepareResponse>>(
      `/api/payments/prepare/${orderId}`,
    ),

  confirm: (req: PaymentConfirmRequest) =>
    client.post<ApiResponse<PaymentResponse>>('/api/payments/confirm', req),
};
