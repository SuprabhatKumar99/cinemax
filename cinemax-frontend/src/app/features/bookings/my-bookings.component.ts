// src/app/features/bookings/my-bookings.component.ts
import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { BookingService } from '../../core/services/api.service';
import { BookingResponse } from '../../core/models';

@Component({
  selector: 'app-my-bookings',
  templateUrl: './my-bookings.component.html',
  styleUrls: ['./my-bookings.component.scss']
})
export class MyBookingsComponent implements OnInit {

  bookings:         BookingResponse[] = [];
  filteredBookings: BookingResponse[] = [];
  loading           = true;
  activeFilter      = 'all';
  expandedId:       string | null = null;

  currentPage  = 0;
  totalPages   = 1;
  pageSize     = 10;

  filters = [
    { label: 'All',       value: 'all' },
    { label: 'Confirmed', value: 'CONFIRMED' },
    { label: 'Cancelled', value: 'CANCELLED' },
    { label: 'Pending',   value: 'PENDING' },
  ];

  constructor(
    private bookingService: BookingService,
    private router:         Router
  ) {}

  ngOnInit() { this.loadPage(0); }

  loadPage(page: number) {
    this.loading     = true;
    this.currentPage = page;

    this.bookingService.getMyBookings(page, this.pageSize).subscribe({
      next: (resp) => {
        this.bookings    = resp.content;
        this.totalPages  = resp.totalPages;
        this.applyFilter();
        this.loading     = false;
      },
      error: () => { this.loading = false; }
    });
  }

  setFilter(filter: string) {
    this.activeFilter = filter;
    this.applyFilter();
  }

  applyFilter() {
    this.filteredBookings = this.activeFilter === 'all'
      ? this.bookings
      : this.bookings.filter(b => b.status === this.activeFilter);
  }

  viewTicket(booking: BookingResponse) {
    this.expandedId = this.expandedId === booking.id ? null : booking.id;
  }

  downloadQr(booking: BookingResponse) {
    if (!booking.qrCodeUrl) return;
    const a       = document.createElement('a');
    a.href        = booking.qrCodeUrl;
    a.download    = `CinemaX-${booking.bookingRef}.png`;
    a.click();
  }

  requestRefund(booking: BookingResponse) {
    if (!confirm(`Cancel booking ${booking.bookingRef}? A refund will be processed in 5-7 days.`)) return;

    this.bookingService.cancelBooking(booking.id).subscribe({
      next:  () => this.loadPage(this.currentPage),
      error: (err) => alert(err.error?.message || 'Cancellation failed.')
    });
  }

  get pageNumbers(): number[] {
    return Array.from({ length: this.totalPages }, (_, i) => i);
  }
}
