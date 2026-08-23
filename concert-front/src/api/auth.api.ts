import client from './client';
import type { ApiResponse } from '../types/common';
import type { LoginRequest, LoginResponse, SignUpRequest } from '../types/auth';

export const authApi = {
  signup: (req: SignUpRequest) =>
    client.post<ApiResponse<void>>('/api/auth/signup', req),

  login: (req: LoginRequest) =>
    client.post<ApiResponse<LoginResponse>>('/api/auth/login', req),

  logout: () =>
    client.get<ApiResponse<void>>('/api/auth/logout'),

  me: () =>
    client.get<ApiResponse<LoginResponse>>('/api/auth/me'),
};
