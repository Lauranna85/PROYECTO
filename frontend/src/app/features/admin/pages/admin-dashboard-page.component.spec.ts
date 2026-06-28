import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { AdminDashboardPageComponent } from './admin-dashboard-page.component';

describe('AdminDashboardPageComponent', () => {
  it('renders coherent admin entry points', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminDashboardPageComponent],
      providers: [provideRouter([])]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminDashboardPageComponent);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Aprobaciones pendientes de miembros');
    expect(text).toContain('Reservas pendientes');
    expect(text).toContain('Clases pendientes');
    expect(text).toContain('Administración de campeonatos');
  });
});
