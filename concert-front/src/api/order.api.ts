import client from './client';
import type { ApiResponse } from '../types/common';
import type {
  SeatHoldRequest,
  ReservationResponse,
  OrderCreateRequest,
  OrderResponse,
} from '../types/order';

export const reservationApi = {
  hold: (req: SeatHoldRequest) =>
    client.post<ApiResponse<ReservationResponse>>('/api/reservations/hold', req),

  getBySchedule: (scheduleId: number) =>
    client.get<ApiResponse<ReservationResponse>>(
      `/api/reservations/schedules/${scheduleId}`,
    ),
};

export const orderApi = {
  create: (req: OrderCreateRequest) =>
    client.post<ApiResponse<OrderResponse>>('/api/orders', req),

  list: (page = 0, size = 10) =>
    client.get<ApiResponse<OrderResponse[]>>('/api/orders', {
      params: { page, size },
    }),

  cancelRequest: (orderId: number) =>
    client.post<ApiResponse<void>>(`/api/orders/${orderId}/cancel-request`),
};
