import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { reservationApi, orderApi } from '../../api/order.api';
import { OrderSummary } from './components/OrderSummary';
import { Loading } from '../../components/Loading';
import type { ApiResponse } from '../../types/common';
import { isAxiosError } from 'axios';

export function OrderCreatePage() {
  const location = useLocation();
  const navigate = useNavigate();
  const { scheduleId, reservationId } = (location.state ?? {}) as {
    scheduleId?: number;
    reservationId?: number;
  };

  const [couponCode, setCouponCode] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const { data: reservation, isLoading } = useQuery({
    queryKey: ['reservation', scheduleId],
    queryFn: () =>
      reservationApi.getBySchedule(scheduleId!).then((res) => res.data.data!),
    enabled: !!scheduleId,
  });

  const handleSubmit = async () => {
    if (!reservationId) return;
    setError('');
    setLoading(true);
    try {
      const res = await orderApi.create({
        reservationId,
        couponCode: couponCode || undefined,
      });
      const order = res.data.data!;
      navigate(`/payments/${order.orderId}`);
    } catch (err) {
      if (isAxiosError<ApiResponse<void>>(err) && err.response?.data?.error) {
        setError(err.response.data.error.errorMessage);
      } else {
        setError('주문 생성에 실패했습니다.');
      }
    } finally {
      setLoading(false);
    }
  };

  if (isLoading) return <Loading />;

  if (!reservation) {
    return (
      <div className="py-20 text-center">
        <p className="text-gray-500">예약 정보를 찾을 수 없습니다.</p>
        <button
          type="button"
          onClick={() => navigate('/')}
          className="mt-4 rounded-md bg-indigo-600 px-4 py-2 text-sm text-white hover:bg-indigo-700"
        >
          홈으로
        </button>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-lg">
      <h1 className="mb-6 text-2xl font-bold text-gray-900">주문 확인</h1>

      <OrderSummary reservation={reservation} />

      <div className="mt-4">
        <label htmlFor="couponCode" className="mb-1 block text-sm font-medium text-gray-700">
          쿠폰 코드 (선택)
        </label>
        <input
          id="couponCode"
          type="text"
          value={couponCode}
          onChange={(e) => setCouponCode(e.target.value)}
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500"
          placeholder="쿠폰 코드 입력"
        />
      </div>

      {error && (
        <div className="mt-3 rounded-md bg-red-50 p-3 text-sm text-red-600">{error}</div>
      )}

      <button
        type="button"
        onClick={handleSubmit}
        disabled={loading}
        className="mt-6 w-full rounded-md bg-indigo-600 py-2.5 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-50"
      >
        {loading ? '처리 중...' : '결제하기'}
      </button>
    </div>
  );
}
