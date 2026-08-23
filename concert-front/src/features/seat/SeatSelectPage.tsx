import { useState, useCallback, useEffect, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useSeats } from '../../hooks/useSeats';
import { useReservationTimer } from '../../hooks/useReservationTimer';
import { reservationApi } from '../../api/order.api';
import { concertApi } from '../../api/concert.api';
import type { SeatResponse } from '../../types/concert';
import type { ReservationResponse } from '../../types/order';
import type { ApiResponse } from '../../types/common';
import { isAxiosError } from 'axios';
import { SeatMap } from './components/SeatMap';
import { SeatLegend } from './components/SeatLegend';
import { SelectedSeatList } from './components/SelectedSeatList';
import { VenueMap } from './components/VenueMap';
import { Loading } from '../../components/Loading';

export function SeatSelectPage() {
  const { scheduleId } = useParams<{ scheduleId: string }>();
  const id = Number(scheduleId);
  const navigate = useNavigate();

  const { seats, isLoading } = useSeats(id);
  const [selectedIds, setSelectedIds] = useState<Set<number>>(new Set());
  const [selectedSection, setSelectedSection] = useState<string | null>(null);
  const heldSeatIds = useRef<Set<number>>(new Set());
  const [reservation, setReservation] = useState<ReservationResponse | null>(null);
  const [error, setError] = useState('');
  const [holding, setHolding] = useState(false);
  const navigatingToOrder = useRef(false);

  // 페이지 이탈 시 hold된 좌석 release (주문 페이지 이동 제외)
  useEffect(() => {
    return () => {
      if (navigatingToOrder.current) return;
      const seatIds = heldSeatIds.current;
      if (seatIds.size === 0) return;
      for (const seatId of seatIds) {
        concertApi.releaseSeat(seatId).catch(() => {});
      }
    };
  }, []);

  // 브라우저 닫기/새로고침 시에도 release
  useEffect(() => {
    const handleBeforeUnload = () => {
      if (navigatingToOrder.current) return;
      for (const seatId of heldSeatIds.current) {
        fetch(`/api/seats/${seatId}/release`, { method: 'PATCH', keepalive: true });
      }
    };
    window.addEventListener('beforeunload', handleBeforeUnload);
    return () => window.removeEventListener('beforeunload', handleBeforeUnload);
  }, []);

  // 페이지 마운트 시 기존 예약이 있으면 복원
  const restoredReservation = useRef(false);
  useEffect(() => {
    reservationApi
      .getBySchedule(id)
      .then((res) => {
        const data = res.data.data;
        if (data && data.status === 'HOLDING') {
          setReservation(data);
          const seatIds = new Set(data.seats.map((s) => s.seatId));
          heldSeatIds.current = seatIds;
          setSelectedIds(seatIds);
          restoredReservation.current = true;
        }
      })
      .catch(() => {
        /* 기존 예약 없음 */
      });
  }, [id]);

  // 기존 예약 복원 후 seats 로드 완료 시 해당 구역으로 자동 진입
  useEffect(() => {
    if (!restoredReservation.current || seats.length === 0 || selectedSection !== null) return;
    const firstHeldSeat = seats.find((s) => heldSeatIds.current.has(s.seatId));
    if (firstHeldSeat) {
      setSelectedSection(firstHeldSeat.section);
      restoredReservation.current = false;
    }
  }, [seats, selectedSection]);

  const { display, isExpired } = useReservationTimer(
    reservation?.expiredDate ?? null,
  );

  const selectedSeats = seats.filter((s) => selectedIds.has(s.seatId));

  const handleSelect = useCallback(
    async (seat: SeatResponse) => {
      // 이미 hold된 좌석 → API 재호출 없이 선택/해제만 토글
      if (heldSeatIds.current.has(seat.seatId) && seat.status === 'TEMPORARILY_HELD') {
        setSelectedIds((prev) => {
          const next = new Set(prev);
          if (next.has(seat.seatId)) {
            next.delete(seat.seatId);
          } else {
            next.add(seat.seatId);
          }
          return next;
        });
        return;
      }

      // 서버에서 hold가 만료되어 AVAILABLE로 변경된 경우 로컬 상태 동기화
      if (heldSeatIds.current.has(seat.seatId) && seat.status === 'AVAILABLE') {
        heldSeatIds.current.delete(seat.seatId);
        setSelectedIds((prev) => {
          const next = new Set(prev);
          next.delete(seat.seatId);
          return next;
        });
      }

      setError('');
      setHolding(true);
      try {
        const res = await reservationApi.hold({ scheduleId: id, seatId: seat.seatId });
        const data = res.data.data!;
        setReservation(data);
        // 서버 응답 기준으로 heldSeatIds 동기화 (Set으로 중복 제거)
        const seatIds = new Set(data.seats.map((s) => s.seatId));
        heldSeatIds.current = seatIds;
        setSelectedIds((prev) => new Set([...prev, ...seatIds]));
      } catch (err) {
        if (isAxiosError<ApiResponse<void>>(err) && err.response?.data?.error) {
          setError(err.response.data.error.errorMessage);
        } else {
          setError('좌석 선택에 실패했습니다.');
        }
      } finally {
        setHolding(false);
      }
    },
    [id],
  );

  const handleRemove = useCallback((seatId: number) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      next.delete(seatId);
      return next;
    });
  }, []);

  const handleOrder = () => {
    if (!reservation) return;
    navigatingToOrder.current = true;
    navigate('/orders/new', {
      state: { scheduleId: id, reservationId: reservation.reservationId },
    });
  };

  if (isLoading) return <Loading />;

  if (isExpired) {
    return (
      <div className="py-20 text-center">
        <p className="text-lg font-semibold text-red-600">예약 시간이 만료되었습니다.</p>
        <p className="mt-2 text-sm text-gray-500">좌석을 다시 선택해주세요.</p>
        <button
          type="button"
          onClick={() => {
            for (const seatId of heldSeatIds.current) {
              concertApi.releaseSeat(seatId).catch(() => {});
            }
            setSelectedIds(new Set());
            setReservation(null);
            heldSeatIds.current = new Set();
            setSelectedSection(null);
          }}
          className="mt-4 rounded-md bg-indigo-600 px-4 py-2 text-sm text-white hover:bg-indigo-700"
        >
          다시 선택
        </button>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-6 lg:flex-row">
      {/* 좌석 맵 / 구역도 */}
      <div className="flex-1">
        <div className="mb-4 flex items-center justify-between">
          <h1 className="text-xl font-bold text-gray-900">좌석 선택</h1>
          {reservation && (
            <span className="rounded-md bg-orange-100 px-3 py-1 text-sm font-medium text-orange-700">
              남은 시간: {display}
            </span>
          )}
        </div>
        {error && (
          <div className="mt-3 rounded-md bg-red-50 p-3 text-sm text-red-600">{error}</div>
        )}
        {selectedSection === null ? (
          <div className="mt-4">
            <VenueMap seats={seats} onSelectSection={setSelectedSection} />
          </div>
        ) : (
          <>
            <button
              type="button"
              onClick={() => setSelectedSection(null)}
              className="mb-3 inline-flex items-center text-sm text-indigo-600 hover:text-indigo-800"
            >
              ← 구역 선택으로
            </button>
            <SeatLegend />
            <div className="mt-4">
              <SeatMap
                seats={seats.filter((s) => s.section === selectedSection)}
                selectedIds={selectedIds}
                heldSeatIds={heldSeatIds.current}
                onSelect={handleSelect}
              />
            </div>
            {holding && (
              <p className="mt-2 text-sm text-gray-400">좌석 점유 중...</p>
            )}
          </>
        )}
      </div>

      {/* 선택 좌석 패널 */}
      <div className="w-full lg:w-80">
        <div className="sticky top-4 rounded-lg border border-gray-200 bg-white p-4">
          <h2 className="mb-3 text-lg font-semibold text-gray-900">선택한 좌석</h2>
          <SelectedSeatList seats={selectedSeats} onRemove={handleRemove} />
          {selectedSeats.length > 0 && (
            <>
              <p className="mt-2 text-xs text-gray-400">
                선택한 좌석은 예약 시간 동안 유지됩니다.
              </p>
              <button
                type="button"
                onClick={handleOrder}
                className="mt-4 w-full rounded-md bg-indigo-600 py-2 text-sm font-medium text-white hover:bg-indigo-700"
              >
                주문하기
              </button>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
