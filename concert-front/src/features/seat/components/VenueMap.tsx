import type { SeatResponse } from '../../../types/concert';
import { formatPrice } from '../../../utils/format';

interface SectionInfo {
  section: string;
  total: number;
  available: number;
  price: number;
}

interface Props {
  seats: SeatResponse[];
  onSelectSection: (section: string) => void;
}

function aggregateSections(seats: SeatResponse[]): Map<string, SectionInfo> {
  const map = new Map<string, SectionInfo>();

  for (const seat of seats) {
    const entry = map.get(seat.section) ?? { section: seat.section, total: 0, available: 0, price: seat.price };
    entry.total++;
    if (seat.status === 'AVAILABLE') entry.available++;
    map.set(seat.section, entry);
  }

  return map;
}

function SectionBlock({
  info,
  onSelect,
  className = '',
}: {
  info: SectionInfo | undefined;
  onSelect: (section: string) => void;
  className?: string;
}) {
  if (!info) return null;

  const soldOut = info.available === 0;

  return (
    <button
      type="button"
      disabled={soldOut}
      onClick={() => onSelect(info.section)}
      className={`rounded-lg border-2 p-3 text-center transition ${
        soldOut
          ? 'cursor-not-allowed border-gray-200 bg-gray-50 text-gray-400'
          : 'border-indigo-200 bg-indigo-50 text-gray-900 hover:border-indigo-400 hover:bg-indigo-100'
      } ${className}`}
    >
      <div className="text-base font-bold">{info.section}</div>
      <div className="mt-1 text-xs text-gray-500">{formatPrice(info.price)}</div>
      <div className="mt-1 text-xs">
        {soldOut ? (
          <span className="font-medium text-gray-400">매진</span>
        ) : (
          <span className="font-medium text-indigo-600">
            잔여 {info.available}/{info.total}
          </span>
        )}
      </div>
    </button>
  );
}

export function VenueMap({ seats, onSelectSection }: Props) {
  const sectionMap = aggregateSections(seats);

  if (sectionMap.size === 0) {
    return (
      <div className="space-y-4">
        <div className="mx-auto w-2/3 rounded-md bg-gray-800 py-2 text-center text-sm font-medium text-white">
          STAGE
        </div>
        <p className="py-4 text-center text-sm text-gray-400">좌석 정보가 없습니다.</p>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-lg space-y-2">
      {/* 무대 */}
      <div className="mx-auto w-2/3 rounded-md bg-gray-800 py-2 text-center text-sm font-medium text-white">
        STAGE
      </div>

      {/* VIP — 전체 너비 */}
      <SectionBlock info={sectionMap.get('VIP')} onSelect={onSelectSection} className="w-full" />

      {/* R, S, A — 중앙 배치, 좌우 여백 */}
      <div className="grid grid-cols-4 gap-2">
        <div className="col-span-1" />
        <SectionBlock info={sectionMap.get('R')} onSelect={onSelectSection} className="col-span-2 w-full" />
        <div className="col-span-1" />
      </div>
      <div className="grid grid-cols-4 gap-2">
        <div className="col-span-1" />
        <SectionBlock info={sectionMap.get('S')} onSelect={onSelectSection} className="col-span-2 w-full" />
        <div className="col-span-1" />
      </div>
      <div className="grid grid-cols-4 gap-2">
        <div className="col-span-1" />
        <SectionBlock info={sectionMap.get('A')} onSelect={onSelectSection} className="col-span-2 w-full" />
        <div className="col-span-1" />
      </div>

      {/* B, C — 좌우 분리 */}
      <div className="grid grid-cols-2 gap-2">
        <SectionBlock info={sectionMap.get('B')} onSelect={onSelectSection} className="w-full" />
        <SectionBlock info={sectionMap.get('C')} onSelect={onSelectSection} className="w-full" />
      </div>

      {/* SECTION_ORDER에 없는 추가 구역 */}
      {[...sectionMap.keys()]
        .filter((s) => !['VIP', 'R', 'S', 'A', 'B', 'C'].includes(s))
        .map((s) => (
          <SectionBlock key={s} info={sectionMap.get(s)} onSelect={onSelectSection} className="w-full" />
        ))}
    </div>
  );
}
