import type { SeatResponse } from '../../../types/concert';
import { formatPrice } from '../../../utils/format';

interface Props {
  seats: SeatResponse[];
  onRemove: (seatId: number) => void;
}

export function SelectedSeatList({ seats, onRemove }: Props) {
  const total = seats.reduce((sum, s) => sum + s.price, 0);

  if (seats.length === 0) {
    return <p className="py-4 text-sm text-gray-400">좌석을 선택해주세요.</p>;
  }

  return (
    <div className="space-y-2">
      {seats.map((seat) => (
        <div
          key={seat.seatId}
          className="flex items-center justify-between rounded-md border border-gray-200 px-3 py-2"
        >
          <span className="text-sm text-gray-700">
            {seat.section} {seat.seatRow}열 {seat.seatNumber}번
          </span>
          <div className="flex items-center gap-2">
            <span className="text-sm font-medium text-gray-900">
              {formatPrice(seat.price)}
            </span>
            <button
              type="button"
              onClick={() => onRemove(seat.seatId)}
              className="text-xs text-red-500 hover:text-red-700"
            >
              취소
            </button>
          </div>
        </div>
      ))}
      <div className="flex items-center justify-between border-t border-gray-200 pt-2">
        <span className="text-sm font-medium text-gray-700">합계</span>
        <span className="text-base font-bold text-gray-900">{formatPrice(total)}</span>
      </div>
    </div>
  );
}
