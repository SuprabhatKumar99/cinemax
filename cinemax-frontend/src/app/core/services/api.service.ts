// src/app/core/services/api.service.ts  — FINAL consolidated
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  Movie, MovieSearchResult, Show, SeatAvailabilityResponse,
  LockSeatsRequest, LockSeatsResponse, CreateBookingRequest,
  BookingResponse, InitiatePaymentResponse, PageResponse
} from '../models';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class MovieService {
  private base = `${environment.apiUrl}/api/v1`;
  constructor(private http: HttpClient) {}

  getMovies(status?: string, page = 0, size = 20): Observable<PageResponse<Movie>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (status) params = params.set('status', status);
    return this.http.get<PageResponse<Movie>>(`${this.base}/movies`, { params });
  }
  getMovie(id: string): Observable<Movie> {
    return this.http.get<Movie>(`${this.base}/movies/${id}`);
  }
  searchMovies(q: string, nowShowing = false, from = 0, size = 20): Observable<MovieSearchResult[]> {
    const params = new HttpParams().set('q', q).set('nowShowing', nowShowing).set('from', from).set('size', size);
    return this.http.get<MovieSearchResult[]>(`${this.base}/movies/search`, { params });
  }
  autocomplete(q: string): Observable<string[]> {
    return this.http.get<string[]>(`${this.base}/movies/search/autocomplete`, {
      params: new HttpParams().set('q', q).set('size', 5)
    });
  }
  filterMovies(genre?: string, language?: string, status?: string): Observable<MovieSearchResult[]> {
    let params = new HttpParams();
    if (genre)    params = params.set('genre', genre);
    if (language) params = params.set('language', language);
    if (status)   params = params.set('status', status);
    return this.http.get<MovieSearchResult[]>(`${this.base}/movies/search/filter`, { params });
  }
  getShowsForMovie(movieId: string, city: string): Observable<Show[]> {
    return this.http.get<Show[]>(`${this.base}/shows`, {
      params: new HttpParams().set('movieId', movieId).set('city', city)
    });
  }
}

@Injectable({ providedIn: 'root' })
export class BookingService {
  private base = `${environment.apiUrl}/api/v1`;
  constructor(private http: HttpClient) {}

  getSeatAvailability(showId: string): Observable<SeatAvailabilityResponse> {
    return this.http.get<SeatAvailabilityResponse>(`${this.base}/bookings/shows/${showId}/seats`);
  }
  lockSeats(req: LockSeatsRequest): Observable<LockSeatsResponse> {
    return this.http.post<LockSeatsResponse>(`${this.base}/bookings/lock`, req);
  }
  createBooking(req: CreateBookingRequest): Observable<BookingResponse> {
    return this.http.post<BookingResponse>(`${this.base}/bookings`, req);
  }
  initiatePayment(bookingId: string): Observable<InitiatePaymentResponse> {
    return this.http.post<InitiatePaymentResponse>(`${this.base}/payments/initiate`, { bookingId });
  }
  verifyPayment(req: { gatewayOrderId: string; gatewayPaymentId: string; gatewaySignature: string }): Observable<void> {
    return this.http.post<void>(`${this.base}/payments/verify`, req);
  }
  getMyBookings(page = 0, size = 10): Observable<PageResponse<BookingResponse>> {
    return this.http.get<PageResponse<BookingResponse>>(`${this.base}/bookings`, {
      params: new HttpParams().set('page', page).set('size', size)
    });
  }
  getBookingByRef(ref: string): Observable<BookingResponse> {
    return this.http.get<BookingResponse>(`${this.base}/bookings/${ref}`);
  }
  cancelBooking(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/bookings/${id}`);
  }
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private base = `${environment.apiUrl}/api/v1/auth`;
  private readonly TOKEN_KEY = 'cx_access_token';
  private readonly REFRESH_KEY = 'cx_refresh_token';
  private readonly USER_KEY = 'cx_user';
  constructor(private http: HttpClient) {}

  register(email: string, password: string, name: string, phone: string) {
    return this.http.post<any>(`${this.base}/register`, { email, password, name, phone });
  }
  login(email: string, password: string) {
    return this.http.post<any>(`${this.base}/login`, { email, password });
  }
  logout(): Observable<any> {
    return this.http.post(`${this.base}/logout`,
      this.getRefreshToken() ? { refreshToken: this.getRefreshToken() } : {});
  }
  refreshToken(): Observable<any> {
    return this.http.post<any>(`${this.base}/refresh`, { refreshToken: this.getRefreshToken() });
  }
  saveSession(resp: any): void {
    localStorage.setItem(this.TOKEN_KEY, resp.accessToken);
    localStorage.setItem(this.REFRESH_KEY, resp.refreshToken);
    localStorage.setItem(this.USER_KEY, JSON.stringify(resp.user));
  }
  clearSession(): void {
    [this.TOKEN_KEY, this.REFRESH_KEY, this.USER_KEY].forEach(k => localStorage.removeItem(k));
  }
  getToken(): string | null        { return localStorage.getItem(this.TOKEN_KEY); }
  getRefreshToken(): string | null { return localStorage.getItem(this.REFRESH_KEY); }
  getUser(): any { const u = localStorage.getItem(this.USER_KEY); return u ? JSON.parse(u) : null; }
  isLoggedIn(): boolean { return !!this.getToken(); }
}
