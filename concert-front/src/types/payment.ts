export interface PaymentPrepareResponse {
  orderId: number;
  orderNumber: string;
  amount: number;
}

export interface PaymentConfirmRequest {
  paymentKey: string;
  orderNumber: string;
  orderId: number;
  amount: number;
}

export interface PaymentResponse {
  paymentId: number;
  orderId: number;
  paymentKey: string;
  totalAmount: number;
  refundedAmount: number;
  method: string;
  status: PaymentStatus;
}

export type PaymentStatus =
  | 'PENDING'
  | 'COMPLETED'
  | 'FAILED'
  | 'PARTIALLY_REFUNDED'
  | 'REFUNDED';
