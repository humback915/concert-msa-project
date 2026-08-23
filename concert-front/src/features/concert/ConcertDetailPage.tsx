import { useParams, Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { concertApi } from '../../api/concert.api';
import { ScheduleList } from './components/ScheduleList';
import { Loading } from '../../components/Loading';

export function ConcertDetailPage() {
  const { concertId } = useParams<{ concertId: string }>();
  const id = Number(concertId);

  const { data: concerts } = useQuery({
    queryKey: ['concerts'],
    queryFn: () => concertApi.list().then((res) => res.data.data ?? []),
  });

  const concert = concerts?.find((c) => c.concertId === id);

  const { data: schedules, isLoading } = useQuery({
    queryKey: ['schedules', id],
    queryFn: () => concertApi.schedules(id).then((res) => res.data.data ?? []),
    enabled: !Number.isNaN(id),
  });

  if (isLoading) return <Loading />;

  return (
    <div>
      <Link to="/" className="mb-4 inline-block text-sm text-gray-500 hover:text-gray-700">
        &larr; 목록으로
      </Link>

      {concert && (
        <div className="mb-6">
          <h1 className="text-2xl font-bold text-gray-900">{concert.name}</h1>
          <p className="mt-2 text-gray-600">{concert.description}</p>
          <span className="mt-2 inline-block rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-medium text-indigo-700">
            {concert.categoryName}
          </span>
        </div>
      )}

      <h2 className="mb-4 text-lg font-semibold text-gray-900">공연 스케줄</h2>
      <ScheduleList schedules={schedules ?? []} />
    </div>
  );
}
