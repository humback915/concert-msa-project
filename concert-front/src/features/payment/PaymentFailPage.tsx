import { useSearchParams, Link } from 'react-router-dom';

export function PaymentFailPage() {
  const [searchParams] = useSearchParams();
  const code = searchParams.get('code') ?? '알 수 없는 오류';
  const message = searchParams.get('message') ?? '결제 처리 중 문제가 발생했습니다.';

  return (
    <div className="py-20 text-center">
      <div className="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-red-100">
        <svg className="h-8 w-8 text-red-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
        </svg>
      </div>
      <h1 className="text-2xl font-bold text-gray-900">결제에 실패했습니다</h1>
      <p className="mt-2 text-gray-500">{message}</p>
      <p className="mt-1 text-xs text-gray-400">오류 코드: {code}</p>
      <div className="mt-6 flex justify-center gap-3">
        <button
          type="button"
          onClick={() => window.history.back()}
          className="rounded-md border border-gray-300 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50"
        >
          다시 시도
        </button>
        <Link
          to="/orders"
          className="rounded-md bg-indigo-600 px-4 py-2 text-sm text-white hover:bg-indigo-700"
        >
          주문 내역
        </Link>
      </div>
    </div>
  );
}
