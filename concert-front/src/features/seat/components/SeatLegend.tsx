const items = [
  { color: 'bg-blue-500', label: '선택 가능' },
  { color: 'bg-green-500', label: '내가 선택' },
  { color: 'bg-green-200', label: '선택 해제 (재선택 가능)' },
  { color: 'bg-yellow-400', label: '다른 사용자 점유' },
  { color: 'bg-gray-300', label: '판매 완료' },
];

export function SeatLegend() {
  return (
    <div className="flex flex-wrap gap-4">
      {items.map((item) => (
        <div key={item.label} className="flex items-center gap-1.5">
          <span className={`inline-block h-4 w-4 rounded ${item.color}`} />
          <span className="text-xs text-gray-600">{item.label}</span>
        </div>
      ))}
    </div>
  );
}
