import { useQuery, useQueryClient } from '@tanstack/react-query';
import { orderApi } from '../../api/order.api';
import { OrderCard } from './components/OrderCard';
import { Loading } from '../../components/Loading';
import { useState } from 'react';

export function OrderListPage() {
  const queryClient = useQueryClient();
  const [cancelling, setCancelling] = useState<number | null>(null);

  const { data: orders, isLoading } = useQuery({
    queryKey: ['orders'],
    queryFn: () => orderApi.list().then((res) => res.data.data ?? []),
  });

  const handleCancel = async (orderId: number) => {
    if (!confirm('주문을 취소하시겠습니까?')) return;
    setCancelling(orderId);
    try {
      await orderApi.cancelRequest(orderId);
      await queryClient.invalidateQueries({ queryKey: ['orders'] });
    } catch {
      alert('취소 요청에 실패했습니다.');
    } finally {
      setCancelling(null);
    }
  };

  if (isLoading) return <Loading />;

  if (!orders || orders.length === 0) {
    return <p className="py-20 text-center text-gray-400">주문 내역이 없습니다.</p>;
  }

  return (
    <div>
      <h1 className="mb-6 text-2xl font-bold text-gray-900">주문 내역</h1>
      <div className="space-y-4">
        {orders.map((order) => (
          <div key={order.orderId} className={cancelling === order.orderId ? 'opacity-50' : ''}>
            <OrderCard order={order} onCancel={handleCancel} />
          </div>
        ))}
      </div>
    </div>
  );
}
