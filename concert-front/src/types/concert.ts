export interface ConcertResponse {
  concertId: number;
  venueId: number;
  name: string;
  description: string;
  status: ConcertStatus;
  categoryId: number;
  categoryName: string;
}

export type ConcertStatus = 'OPEN' | 'CLOSED';

export interface ConcertScheduleResponse {
  scheduleId: number;
  concertId: number;
  performanceDate: string;
  bookingStartDate: string;
  bookingEndDate: string;
  status: ScheduleStatus;
}

export type ScheduleStatus = 'AVAILABLE' | 'SOLD_OUT' | 'CANCELLED';

export interface SeatResponse {
  seatId: number;
  scheduleId: number;
  venueSeatId: number;
  section: string;
  seatRow: string;
  seatNumber: string;
  price: number;
  status: SeatStatus;
}

export type SeatStatus = 'AVAILABLE' | 'TEMPORARILY_HELD' | 'SOLD';

export interface VenueResponse {
  venueId: number;
  name: string;
}
