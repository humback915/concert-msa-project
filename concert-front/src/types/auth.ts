export interface SignUpRequest {
  email: string;
  password: string;
  name: string;
  gender: 'MALE' | 'FEMALE';
  birthDate: string;
  phone: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  userId: number;
  email: string;
  name: string;
  role: 'USER' | 'ADMIN';
}
