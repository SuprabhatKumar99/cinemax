import { Component, OnInit, HostListener } from '@angular/core';
import { Router } from '@angular/router';
import { Subject, of } from 'rxjs';
import { debounceTime, distinctUntilChanged, switchMap, catchError } from 'rxjs/operators';
import { AuthService, MovieService } from '../../../core/services/api.service';

@Component({
  selector: 'app-navbar',
  templateUrl: './navbar.component.html',
  styleUrls: ['./navbar.component.scss']
})
export class NavbarComponent implements OnInit {
  isScrolled    = false;
  searchFocused = false;
  searchQuery   = '';
  suggestions:    string[] = [];
  isLoggedIn    = false;
  userInitial   = '';

  private searchSubject = new Subject<string>();

  constructor(
    private auth: AuthService,
    private movieService: MovieService,
    private router: Router
  ) {}

  ngOnInit() {
    this.isLoggedIn = this.auth.isLoggedIn();
    const user = this.auth.getUser();
    this.userInitial = user?.name?.[0]?.toUpperCase() || 'U';

    this.searchSubject.pipe(
      debounceTime(200),
      distinctUntilChanged(),
      switchMap(q => q.length >= 2
        ? this.movieService.autocomplete(q).pipe(catchError(() => of([])))
        : of([]))
    ).subscribe(results => this.suggestions = results as string[]);
  }

  @HostListener('window:scroll')
  onScroll() { this.isScrolled = window.scrollY > 60; }

  onSearch()     { this.searchSubject.next(this.searchQuery); }
  onSearchBlur() { setTimeout(() => { this.searchFocused = false; this.suggestions = []; }, 150); }
  clearSearch()  { this.searchQuery = ''; this.suggestions = []; }

  goToSearch() {
    if (this.searchQuery.trim()) {
      this.router.navigate(['/movies'], { queryParams: { q: this.searchQuery } });
      this.searchFocused = false;
    }
  }

  selectSuggestion(s: string) {
    this.searchQuery = s;
    this.goToSearch();
  }

  logout() {
    this.auth.logout().subscribe({
      complete: () => {
        this.auth.clearSession();
        this.isLoggedIn = false;
        this.router.navigate(['/']);
      }
    });
  }
}
