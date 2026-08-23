import { useEffect, useState } from 'react';

/**
 * 백엔드 LocalDateTime(UTC, 타임존 정보 없음)을 UTC로 파싱하여
 * 브라우저 로컬 시간과 비교합니다.
 */
function parseUtcDate(iso: string): number {
  // "2026-08-23T07:30:40.109" → UTC로 취급
  const withZ = iso.endsWith('Z') ? iso : iso + 'Z';
  return new Date(withZ).getTime();
}

export function useReservationTimer(expiredDate: string | null) {
  const [remaining, setRemaining] = useState<number>(0);

  useEffect(() => {
    if (!expiredDate) {
      setRemaining(0);
      return;
    }

    const calc = () => {
      const diff = parseUtcDate(expiredDate) - Date.now();
      return Math.max(0, Math.floor(diff / 1000));
    };

    setRemaining(calc());

    const timer = setInterval(() => {
      const r = calc();
      setRemaining(r);
      if (r <= 0) clearInterval(timer);
    }, 1000);

    return () => clearInterval(timer);
  }, [expiredDate]);

  const minutes = Math.floor(remaining / 60);
  const seconds = remaining % 60;
  const display = `${minutes}:${seconds.toString().padStart(2, '0')}`;
  const isExpired = expiredDate !== null && remaining <= 0;

  return { remaining, minutes, seconds, display, isExpired };
}
