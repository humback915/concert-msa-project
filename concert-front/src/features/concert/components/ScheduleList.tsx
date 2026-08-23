import { Link } from 'react-router-dom';
import type { ConcertScheduleResponse } from '../../../types/concert';
import { formatDateTime } from '../../../utils/format';

interface Props {
  schedules: ConcertScheduleResponse[];
}

const statusLabel: Record<string, string> = {
  AVAILABLE: '예매 가능',
  SOLD_OUT: '매진',
  CANCELLED: '취소됨',
};

export function ScheduleList({ schedules }: Props) {
  if (schedules.length === 0) {
    return <p className="py-8 text-center text-gray-400">등록된 스케줄이 없습니다.</p>;
  }

  return (
    <div className="space-y-3">
      {schedules.map((s) => (
        <div
          key={s.scheduleId}
          className="flex items-center justify-between rounded-lg border border-gray-200 bg-white p-4"
        >
          <div>
            <p className="font-medium text-gray-900">
              {formatDateTime(s.performanceDate)}
            </p>
            <p className="mt-1 text-xs text-gray-400">
              예매 기간: {formatDateTime(s.bookingStartDate)} ~ {formatDateTime(s.bookingEndDate)}
            </p>
          </div>
          <div className="flex items-center gap-3">
            <span
              className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${
                s.status === 'AVAILABLE'
                  ? 'bg-green-50 text-green-700'
                  : s.status === 'SOLD_OUT'
                    ? 'bg-red-50 text-red-600'
                    : 'bg-gray-100 text-gray-500'
              }`}
            >
              {statusLabel[s.status] ?? s.status}
            </span>
            {s.status === 'AVAILABLE' && (
              <Link
                to={`/seats/${s.scheduleId}`}
                className="rounded-md bg-indigo-600 px-3 py-1.5 text-sm text-white hover:bg-indigo-700"
              >
                좌석 선택
              </Link>
            )}
          </div>
        </div>
      ))}
    </div>
  );
}
