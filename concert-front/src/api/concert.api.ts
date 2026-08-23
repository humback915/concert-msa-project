import client from './client';
import type { ApiResponse } from '../types/common';
import type {
  ConcertResponse,
  ConcertScheduleResponse,
  SeatResponse,
} from '../types/concert';

export const concertApi = {
  list: () =>
    client.get<ApiResponse<ConcertResponse[]>>('/api/concerts'),

  schedules: (concertId: number) =>
    client.get<ApiResponse<ConcertScheduleResponse[]>>(
      `/api/concerts/${concertId}/schedules`,
    ),

  seats: (scheduleId: number) =>
    client.get<ApiResponse<SeatResponse[]>>(
      `/api/seats/schedules/${scheduleId}`,
    ),

  releaseSeat: (seatId: number) =>
    client.patch<ApiResponse<void>>(`/api/seats/${seatId}/release`),
};
