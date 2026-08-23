import type { OrderResponse } from '../../../types/order';
import { formatPrice } from '../../../utils/format';

interface Props {
  order: OrderResponse;
  onCancel: (orderId: number) => void;
}

const statusLabel: Record<string, string> = {
  PENDING_PAYMENT: '결제 대기',
  COMPLETED: '결제 완료',
};

const itemStatusLabel: Record<string, string> = {
  ORDERED: '주문 완료',
  CANCEL_REQUESTED: '취소 요청',
  CANCELLED: '취소 완료',
  REFUND_REQUESTED: '환불 요청',
  REFUNDED: '환불 완료',
};

export function OrderCard({ order, onCancel }: Props) {
  const canCancel = order.status === 'COMPLETED';

  return (
    <div className="rounded-lg border border-gray-200 bg-white p-5">
      <div className="flex items-center justify-between">
        <span className="text-sm font-medium text-gray-900">
          주문 #{order.orderId}
        </span>
        <span
          className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${
            order.status === 'COMPLETED'
              ? 'bg-green-50 text-green-700'
              : 'bg-yellow-50 text-yellow-700'
          }`}
        >
          {statusLabel[order.status] ?? order.status}
        </span>
      </div>

      <div className="mt-3 space-y-1.5">
        {order.items.map((item) => (
          <div
            key={item.orderItemId}
            className="flex items-center justify-between text-sm"
          >
            <span className="text-gray-600">좌석 #{item.seatId}</span>
            <div className="flex items-center gap-2">
              <span className="text-gray-900">{formatPrice(item.price)}</span>
              <span className="text-xs text-gray-400">
                {itemStatusLabel[item.status] ?? item.status}
              </span>
            </div>
          </div>
        ))}
      </div>

      <div className="mt-3 flex items-center justify-between border-t border-gray-200 pt-3">
        <div className="text-sm">
          <span className="text-gray-500">합계: </span>
          <span className="font-bold text-gray-900">{formatPrice(order.totalAmount)}</span>
          {order.discountAmount > 0 && (
            <span className="ml-2 text-xs text-green-600">
              (-{formatPrice(order.discountAmount)})
            </span>
          )}
        </div>
        {canCancel && (
          <button
            type="button"
            onClick={() => onCancel(order.orderId)}
            className="rounded-md border border-red-300 px-3 py-1 text-xs text-red-600 hover:bg-red-50"
          >
            취소 요청
          </button>
        )}
      </div>
    </div>
  );
}
