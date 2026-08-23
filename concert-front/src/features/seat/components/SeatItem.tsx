import type { SeatResponse, SeatStatus } from '../../../types/concert';

interface Props {
  seat: SeatResponse;
  isSelected: boolean;
  isHeldByMe: boolean;
  onSelect: (seat: SeatResponse) => void;
}

const statusStyle: Record<SeatStatus, string> = {
  AVAILABLE: 'bg-blue-500 hover:bg-blue-600 cursor-pointer text-white',
  TEMPORARILY_HELD: 'bg-yellow-400 cursor-not-allowed text-yellow-900',
  SOLD: 'bg-gray-300 cursor-not-allowed text-gray-500',
};

const selectedStyle = 'bg-green-500 hover:bg-green-600 cursor-pointer text-white ring-2 ring-green-300';
// 내가 hold했지만 선택 해제한 좌석 (재선택 가능)
const heldUnselectedStyle = 'bg-green-200 hover:bg-green-300 cursor-pointer text-green-800 ring-1 ring-green-400';

export function SeatItem({ seat, isSelected, isHeldByMe, onSelect }: Props) {
  // 선택된 좌석 또는 AVAILABLE 좌석은 클릭 가능
  // 내가 hold했지만 해제한 좌석도 클릭 가능 (재선택)
  const canClick = seat.status === 'AVAILABLE' || isSelected || (isHeldByMe && !isSelected);

  let style: string;
  if (isSelected) {
    style = selectedStyle;
  } else if (isHeldByMe) {
    style = heldUnselectedStyle;
  } else {
    style = statusStyle[seat.status];
  }

  return (
    <button
      type="button"
      disabled={!canClick}
      onClick={() => canClick && onSelect(seat)}
      className={`flex h-9 w-9 items-center justify-center rounded-full text-xs font-medium transition ${style}`}
      title={`${seat.section} ${seat.seatRow}열 ${seat.seatNumber}번${isSelected ? ' (선택됨)' : isHeldByMe ? ' (점유 중 - 클릭하여 재선택)' : ''}`}
    >
      {seat.seatNumber}
    </button>
  );
}
