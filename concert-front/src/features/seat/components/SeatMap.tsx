import type { SeatResponse } from '../../../types/concert';
import { SeatItem } from './SeatItem';

interface Props {
  seats: SeatResponse[];
  selectedIds: Set<number>;
  heldSeatIds: Set<number>;
  onSelect: (seat: SeatResponse) => void;
}

export function SeatMap({ seats, selectedIds, heldSeatIds, onSelect }: Props) {
  const sections = seats.reduce<Record<string, Record<string, SeatResponse[]>>>(
    (acc, seat) => {
      if (!acc[seat.section]) acc[seat.section] = {};
      if (!acc[seat.section][seat.seatRow]) acc[seat.section][seat.seatRow] = [];
      acc[seat.section][seat.seatRow].push(seat);
      return acc;
    },
    {},
  );

  return (
    <div className="space-y-6">
      {/* 무대 표시 */}
      <div className="mx-auto w-2/3 rounded-md bg-gray-800 py-2 text-center text-sm font-medium text-white">
        STAGE
      </div>

      {Object.entries(sections).map(([section, rows]) => (
        <div key={section}>
          <h3 className="mb-2 text-sm font-semibold text-gray-700">{section}</h3>
          <div className="space-y-1.5">
            {Object.entries(rows).map(([row, rowSeats]) => (
              <div key={row} className="flex items-center gap-1.5">
                <span className="w-8 text-right text-xs text-gray-400">{row}열</span>
                <div className="flex gap-1">
                  {rowSeats
                    .sort((a, b) => Number(a.seatNumber) - Number(b.seatNumber))
                    .map((seat) => (
                      <SeatItem
                        key={seat.seatId}
                        seat={seat}
                        isSelected={selectedIds.has(seat.seatId)}
                        isHeldByMe={heldSeatIds.has(seat.seatId)}
                        onSelect={onSelect}
                      />
                    ))}
                </div>
              </div>
            ))}
          </div>
        </div>
      ))}
    </div>
  );
}
