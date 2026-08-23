import type { ReservationResponse } from '../../../types/order';
import { formatPrice } from '../../../utils/format';

interface Props {
  reservation: ReservationResponse;
}

export function OrderSummary({ reservation }: Props) {
  // seatId 기준 중복 제거 (백엔드에서 중복 추가된 경우 대비)
  const uniqueSeats = reservation.seats.filter(
    (seat, idx, arr) => arr.findIndex((s) => s.seatId === seat.seatId) === idx,
  );
  const total = uniqueSeats.reduce((sum, s) => sum + s.price, 0);

  return (
    <div className="rounded-lg border border-gray-200 bg-white p-4">
      <h3 className="mb-3 text-sm font-semibold text-gray-700">예약 정보</h3>
      <div className="space-y-2">
        {uniqueSeats.map((seat) => (
          <div
            key={seat.reservationSeatId}
            className="flex items-center justify-between text-sm"
          >
            <span className="text-gray-600">좌석 #{seat.seatId}</span>
            <span className="text-gray-900">{formatPrice(seat.price)}</span>
          </div>
        ))}
      </div>
      <div className="mt-3 flex items-center justify-between border-t border-gray-200 pt-3">
        <span className="text-sm font-medium text-gray-700">합계</span>
        <span className="text-lg font-bold text-gray-900">{formatPrice(total)}</span>
      </div>
    </div>
  );
}
