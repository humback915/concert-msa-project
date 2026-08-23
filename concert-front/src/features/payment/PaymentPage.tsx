import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { paymentApi } from '../../api/payment.api';
import { Loading } from '../../components/Loading';
import type { PaymentPrepareResponse } from '../../types/payment';

declare global {
  interface Window {
    TossPayments?: (clientKey: string) => {
      requestPayment: (
        method: string,
        options: {
          amount: number;
          orderId: string;
          orderName: string;
          successUrl: string;
          failUrl: string;
        },
      ) => Promise<void>;
    };
  }
}

export function PaymentPage() {
  const { orderId } = useParams<{ orderId: string }>();
  const [error, setError] = useState('');
  const [preparing, setPreparing] = useState(true);

  useEffect(() => {
    const prepare = async () => {
      try {
        const res = await paymentApi.prepare(Number(orderId));
        const data = res.data.data as PaymentPrepareResponse;

        const clientKey = import.meta.env.VITE_TOSS_CLIENT_KEY;
        if (!clientKey) {
          setError('결제 설정이 올바르지 않습니다. (VITE_TOSS_CLIENT_KEY)');
          setPreparing(false);
          return;
        }

        const tossPayments = window.TossPayments?.(clientKey);
        if (!tossPayments) {
          setError('결제 모듈을 불러올 수 없습니다.');
          setPreparing(false);
          return;
        }

        const origin = window.location.origin;
        await tossPayments.requestPayment('카드', {
          amount: data.amount,
          orderId: data.orderNumber,
          orderName: '콘서트 티켓',
          successUrl: `${origin}/payments/success`,
          failUrl: `${origin}/payments/fail`,
        });
      } catch {
        setError('결제 준비에 실패했습니다.');
        setPreparing(false);
      }
    };

    prepare();
  }, [orderId]);

  if (error) {
    return (
      <div className="py-20 text-center">
        <p className="text-lg font-semibold text-red-600">{error}</p>
      </div>
    );
  }

  if (preparing) {
    return (
      <div className="py-20 text-center">
        <Loading />
        <p className="mt-4 text-gray-500">결제를 준비하고 있습니다...</p>
      </div>
    );
  }

  return null;
}
