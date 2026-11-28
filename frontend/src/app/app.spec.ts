import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render the shared navigation header and router outlet', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.querySelector('router-outlet')).not.toBeNull();

    const navLinks = Array.from(compiled.querySelectorAll('.app-nav a'));
    expect(navLinks.map((a) => a.textContent?.trim())).toEqual([
      'Projects',
      'Equipment',
    ]);
    expect(navLinks[0].getAttribute('href')).toBe('/projects');
    expect(navLinks[1].getAttribute('href')).toBe('/equipment');
  });
});
