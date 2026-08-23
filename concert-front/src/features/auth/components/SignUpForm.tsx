import { type FormEvent, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { authApi } from '../../../api/auth.api';
import type { SignUpRequest } from '../../../types/auth';
import type { ApiResponse } from '../../../types/common';
import { isAxiosError } from 'axios';

export function SignUpForm() {
  const navigate = useNavigate();

  const [form, setForm] = useState<SignUpRequest>({
    email: '',
    password: '',
    name: '',
    gender: 'MALE',
    birthDate: '',
    phone: '',
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const update = <K extends keyof SignUpRequest>(field: K, value: SignUpRequest[K]) => {
    setForm((prev) => ({ ...prev, [field]: value }));
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      await authApi.signup(form);
      navigate('/login');
    } catch (err) {
      if (isAxiosError<ApiResponse<void>>(err) && err.response?.data?.error) {
        setError(err.response.data.error.errorMessage);
      } else {
        setError('회원가입에 실패했습니다.');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {error && (
        <div className="rounded-md bg-red-50 p-3 text-sm text-red-600">{error}</div>
      )}

      <div>
        <label htmlFor="email" className="mb-1 block text-sm font-medium text-gray-700">
          이메일
        </label>
        <input
          id="email"
          type="email"
          required
          value={form.email}
          onChange={(e) => update('email', e.target.value)}
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500"
          placeholder="example@email.com"
        />
      </div>

      <div>
        <label htmlFor="password" className="mb-1 block text-sm font-medium text-gray-700">
          비밀번호
        </label>
        <input
          id="password"
          type="password"
          required
          minLength={8}
          value={form.password}
          onChange={(e) => update('password', e.target.value)}
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500"
        />
      </div>

      <div>
        <label htmlFor="name" className="mb-1 block text-sm font-medium text-gray-700">
          이름
        </label>
        <input
          id="name"
          type="text"
          required
          maxLength={50}
          value={form.name}
          onChange={(e) => update('name', e.target.value)}
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500"
        />
      </div>

      <div>
        <label htmlFor="gender" className="mb-1 block text-sm font-medium text-gray-700">
          성별
        </label>
        <select
          id="gender"
          value={form.gender}
          onChange={(e) => update('gender', e.target.value as SignUpRequest['gender'])}
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500"
        >
          <option value="MALE">남성</option>
          <option value="FEMALE">여성</option>
        </select>
      </div>

      <div>
        <label htmlFor="birthDate" className="mb-1 block text-sm font-medium text-gray-700">
          생년월일
        </label>
        <input
          id="birthDate"
          type="date"
          required
          value={form.birthDate}
          onChange={(e) => update('birthDate', e.target.value)}
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500"
        />
      </div>

      <div>
        <label htmlFor="phone" className="mb-1 block text-sm font-medium text-gray-700">
          전화번호
        </label>
        <input
          id="phone"
          type="tel"
          required
          pattern="^\d{2,3}-\d{3,4}-\d{4}$"
          value={form.phone}
          onChange={(e) => update('phone', e.target.value)}
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-1 focus:ring-indigo-500"
          placeholder="010-1234-5678"
        />
      </div>

      <button
        type="submit"
        disabled={loading}
        className="w-full rounded-md bg-indigo-600 py-2 text-sm font-medium text-white hover:bg-indigo-700 disabled:opacity-50"
      >
        {loading ? '가입 중...' : '회원가입'}
      </button>
    </form>
  );
}
