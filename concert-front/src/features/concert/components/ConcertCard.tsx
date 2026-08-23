import { Link } from 'react-router-dom';
import type { ConcertResponse } from '../../../types/concert';

interface Props {
  concert: ConcertResponse;
}

export function ConcertCard({ concert }: Props) {
  return (
    <Link
      to={`/concerts/${concert.concertId}`}
      className="block rounded-lg border border-gray-200 bg-white p-5 shadow-sm transition hover:shadow-md"
    >
      <h3 className="text-lg font-semibold text-gray-900">{concert.name}</h3>
      <p className="mt-1 text-sm text-gray-500 line-clamp-2">
        {concert.description}
      </p>
      <div className="mt-3 flex items-center gap-2">
        <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-medium text-indigo-700">
          {concert.categoryName}
        </span>
        <span
          className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${
            concert.status === 'OPEN'
              ? 'bg-green-50 text-green-700'
              : 'bg-gray-100 text-gray-500'
          }`}
        >
          {concert.status === 'OPEN' ? '예매 가능' : '마감'}
        </span>
      </div>
    </Link>
  );
}
