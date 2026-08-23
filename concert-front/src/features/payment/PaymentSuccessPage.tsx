import { useEffect, useState } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import { paymentApi } from '../../api/payment.api';
import { Loading } from '../../components/Loading';

export function PaymentSuccessPage() {
  const [searchParams] = useSearchParams();
  const [status, setStatus] = useState<'loading' | 'success' | 'error'>('loading');
  const [errorMessage, setErrorMessage] = useState('');

  useEffect(() => {
    const confirm = async () => {
      const paymentKey = searchParams.get('paymentKey');
      const orderId = searchParams.get('orderId');
      const amount = searchParams.get('amount');

      if (!paymentKey || !orderId || !amount) {
        setErrorMessage('결제 정보가 올바르지 않습니다.');
        setStatus('error');
        return;
      }

      try {
        await paymentApi.confirm({
          paymentKey,
          orderNumber: orderId,
          orderId: Number(orderId),
          amount: Number(amount),
        });
        setStatus('success');
      } catch {
        setErrorMessage('결제 승인에 실패했습니다.');
        setStatus('error');
      }
    };

    confirm();
  }, [searchParams]);

  if (status === 'loading') {
    return (
      <div className="py-20 text-center">
        <Loading />
        <p className="mt-4 text-gray-500">결제를 확인하고 있습니다...</p>
      </div>
    );
  }

  if (status === 'error') {
    return (
      <div className="py-20 text-center">
        <p className="text-lg font-semibold text-red-600">{errorMessage}</p>
        <Link
          to="/orders"
          className="mt-4 inline-block rounded-md bg-indigo-600 px-4 py-2 text-sm text-white hover:bg-indigo-700"
        >
          주문 내역 보기
        </Link>
      </div>
    );
  }

  return (
    <div className="py-20 text-center">
      <div className="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-green-100">
        <svg className="h-8 w-8 text-green-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
        </svg>
      </div>
      <h1 className="text-2xl font-bold text-gray-900">결제가 완료되었습니다</h1>
      <p className="mt-2 text-gray-500">콘서트 티켓 결제가 정상적으로 처리되었습니다.</p>
      <Link
        to="/orders"
        className="mt-6 inline-block rounded-md bg-indigo-600 px-6 py-2.5 text-sm font-medium text-white hover:bg-indigo-700"
      >
        주문 내역 보기
      </Link>
    </div>
  );
}
