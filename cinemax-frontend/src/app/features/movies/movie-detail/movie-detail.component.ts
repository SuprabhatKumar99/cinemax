// src/app/features/movies/movie-detail/movie-detail.component.ts
import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Movie, Show } from '../../../core/models';
import { MovieService } from '../../../core/services/api.service';

interface TheaterGroup {
  theaterId:   string;
  theaterName: string;
  locality:    string;
  formats:     string[];
  shows:       Show[];
}

interface DateOption {
  day:   string;
  date:  string;
  month: string;
  value: string;   // ISO date string
}

@Component({
  selector: 'app-movie-detail',
  templateUrl: './movie-detail.component.html',
  styleUrls: ['./movie-detail.component.scss']
})
export class MovieDetailComponent implements OnInit {
  movie:            Movie | null = null;
  shows:            Show[]       = [];
  groupedShows:     TheaterGroup[] = [];
  loadingShows      = false;

  selectedCity      = 'Mumbai';
  selectedLanguage  = '';
  selectedDate      = '';
  dateOptions:      DateOption[] = [];
  availableCities   = ['Mumbai', 'Delhi', 'Bangalore', 'Chennai', 'Hyderabad', 'Pune', 'Kolkata'];

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private movieService: MovieService
  ) {}

  ngOnInit() {
    this.buildDateOptions();
    this.selectedDate = this.dateOptions[0].value;

    const movieId = this.route.snapshot.paramMap.get('id')!;
    this.movieService.getMovie(movieId).subscribe({
      next: m => {
        this.movie = m;
        this.selectedLanguage = m.language;
        this.loadShows();
      }
    });
  }

  buildDateOptions() {
    const days   = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
    const months = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];

    for (let i = 0; i < 7; i++) {
      const d = new Date();
      d.setDate(d.getDate() + i);
      this.dateOptions.push({
        day:   i === 0 ? 'Today' : days[d.getDay()],
        date:  String(d.getDate()).padStart(2, '0'),
        month: months[d.getMonth()],
        value: d.toISOString().split('T')[0]
      });
    }
  }

  loadShows() {
    if (!this.movie) return;
    this.loadingShows = true;

    this.movieService.getShowsForMovie(this.movie.id, this.selectedCity).subscribe({
      next: shows => {
        // Filter by date and language
        this.shows = shows.filter(s => {
          const showDate = s.startTime.split('T')[0];
          const langMatch = !this.selectedLanguage || s.language === this.selectedLanguage;
          return showDate === this.selectedDate && langMatch;
        });
        this.groupByTheater();
        this.loadingShows = false;
      },
      error: () => { this.loadingShows = false; }
    });
  }

  groupByTheater() {
    const map = new Map<string, TheaterGroup>();

    for (const show of this.shows) {
      if (!map.has(show.theaterId)) {
        map.set(show.theaterId, {
          theaterId:   show.theaterId,
          theaterName: show.theaterName,
          locality:    show.city,
          formats:     [],
          shows:       []
        });
      }
      const g = map.get(show.theaterId)!;
      g.shows.push(show);
      if (!g.formats.includes(show.screenType)) g.formats.push(show.screenType);
    }

    this.groupedShows = Array.from(map.values())
      .map(g => ({
        ...g,
        shows: g.shows.sort((a, b) =>
          new Date(a.startTime).getTime() - new Date(b.startTime).getTime()
        )
      }));
  }

  selectCity(city: string)     { this.selectedCity = city;     this.loadShows(); }
  selectDate(date: string)     { this.selectedDate = date;     this.loadShows(); }
  selectLanguage(lang: string) { this.selectedLanguage = lang; this.loadShows(); }

  selectShow(show: Show) {
    this.router.navigate(['/booking/seats', show.id], {
      state: { show }
    });
  }

  getAvailClass(show: Show): string {
    if (show.status === 'HOUSEFULL')   return 'avail-full';
    if (show.availableSeats < 10)      return 'avail-low';
    if (show.availableSeats < 30)      return 'avail-filling';
    return 'avail-ok';
  }

  getAvailLabel(show: Show): string {
    if (show.status === 'HOUSEFULL')   return 'Housefull';
    if (show.availableSeats < 10)      return `${show.availableSeats} left`;
    if (show.availableSeats < 30)      return 'Filling fast';
    return 'Available';
  }

  scrollToShowtimes() {
    document.getElementById('showtimes')?.scrollIntoView({ behavior: 'smooth' });
  }
}
