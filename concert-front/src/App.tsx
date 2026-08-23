import { Routes, Route } from 'react-router-dom';
import { Layout } from './components/Layout';
import { ProtectedRoute } from './components/ProtectedRoute';
import { LoginPage } from './features/auth/LoginPage';
import { SignUpPage } from './features/auth/SignUpPage';
import { ConcertListPage } from './features/concert/ConcertListPage';
import { ConcertDetailPage } from './features/concert/ConcertDetailPage';
import { SeatSelectPage } from './features/seat/SeatSelectPage';
import { OrderCreatePage } from './features/order/OrderCreatePage';
import { OrderListPage } from './features/order/OrderListPage';
import { PaymentPage } from './features/payment/PaymentPage';
import { PaymentSuccessPage } from './features/payment/PaymentSuccessPage';
import { PaymentFailPage } from './features/payment/PaymentFailPage';

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        {/* Public */}
        <Route path="/" element={<ConcertListPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignUpPage />} />
        <Route path="/concerts/:concertId" element={<ConcertDetailPage />} />

        {/* Protected */}
        <Route element={<ProtectedRoute />}>
          <Route path="/seats/:scheduleId" element={<SeatSelectPage />} />
          <Route path="/orders/new" element={<OrderCreatePage />} />
          <Route path="/orders" element={<OrderListPage />} />
          <Route path="/payments/:orderId" element={<PaymentPage />} />
          <Route path="/payments/success" element={<PaymentSuccessPage />} />
          <Route path="/payments/fail" element={<PaymentFailPage />} />
        </Route>
      </Route>
    </Routes>
  );
}
