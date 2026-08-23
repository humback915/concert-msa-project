export interface SeatHoldRequest {
  scheduleId: number;
  seatId: number;
}

export interface OrderCreateRequest {
  reservationId: number;
  couponCode?: string;
}

export interface ReservationResponse {
  reservationId: number;
  userId: number;
  scheduleId: number;
  status: ReservationStatus;
  expiredDate: string;
  seats: ReservationSeatResponse[];
}

export interface ReservationSeatResponse {
  reservationSeatId: number;
  seatId: number;
  price: number;
}

export type ReservationStatus = 'HOLDING' | 'ORDERED' | 'EXPIRED' | 'CANCELLED';

export interface OrderResponse {
  orderId: number;
  userId: number;
  reservationId: number;
  totalAmount: number;
  discountAmount: number;
  status: OrderStatus;
  items: OrderItemResponse[];
}

export interface OrderItemResponse {
  orderItemId: number;
  seatId: number;
  price: number;
  status: OrderItemStatus;
}

export type OrderStatus = 'PENDING_PAYMENT' | 'COMPLETED';

export type OrderItemStatus =
  | 'ORDERED'
  | 'CANCEL_REQUESTED'
  | 'CANCELLED'
  | 'REFUND_REQUESTED'
  | 'REFUNDED';

export interface CouponResponse {
  couponId: number;
  couponName: string;
  couponType: CouponType;
  discountValue: number;
  minOrderAmount: number;
  maxDiscountAmount: number;
  startDate: string;
  endDate: string;
  usageLimit: number;
  issuedCount: number;
  isActive: boolean;
}

export type CouponType = 'FIXED_AMOUNT' | 'PERCENTAGE';
