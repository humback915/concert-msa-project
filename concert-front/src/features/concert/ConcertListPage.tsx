import { useQuery } from '@tanstack/react-query';
import { concertApi } from '../../api/concert.api';
import { ConcertCard } from './components/ConcertCard';
import { Loading } from '../../components/Loading';

export function ConcertListPage() {
  const { data: concerts, isLoading } = useQuery({
    queryKey: ['concerts'],
    queryFn: () => concertApi.list().then((res) => res.data.data ?? []),
  });

  if (isLoading) return <Loading />;

  if (!concerts || concerts.length === 0) {
    return <p className="py-20 text-center text-gray-400">등록된 콘서트가 없습니다.</p>;
  }

  return (
    <div>
      <h1 className="mb-6 text-2xl font-bold text-gray-900">콘서트 목록</h1>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {concerts.map((concert) => (
          <ConcertCard key={concert.concertId} concert={concert} />
        ))}
      </div>
    </div>
  );
}
