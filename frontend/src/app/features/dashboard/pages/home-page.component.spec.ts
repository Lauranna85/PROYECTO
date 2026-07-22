import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { HomePageComponent } from './home-page.component';

describe('HomePageComponent', () => {
  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('renders public hero calls to action for guests', async () => {
    await TestBed.configureTestingModule({
      imports: [HomePageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => false,
            member: () => null
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(HomePageComponent);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;

    expect(fixture.nativeElement.querySelector('.hero-copy')).not.toBeNull();
    expect(text).toContain('Tiro con arco, formación y vida de club en un mismo lugar');
    expect(text).toContain('Descubrí entrenamientos, cursos de iniciación y todo lo necesario para sumarte a la comunidad del club.');
    expect(text).toContain('Cursos de iniciación');
    expect(text).toContain('Acceso de socios');
    expect(text).toContain('Entrenamientos con foco y continuidad');
    expect(text).not.toContain('Palmarés');
    expect(text).not.toContain('Secciones principales del club');
    expect(text).not.toContain('Secciones activas');
    expect(text).not.toContain('Cursos abiertos');
    expect(text).not.toContain('Una portada breve y útil');
    expect(text).not.toContain('Solicitar alta');
  });

  it('keeps the authenticated hero focused on the carousel', async () => {
    await TestBed.configureTestingModule({
      imports: [HomePageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: () => true,
            member: () => ({
              id: 12,
              firstName: 'Lucía',
              lastName: 'Pérez',
              email: 'lucia@example.com',
              roles: ['ROLE_STUDENT']
            })
          }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(HomePageComponent);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent;
    const heroText = fixture.nativeElement.querySelector('.hero-banner')?.textContent ?? '';

    expect(fixture.nativeElement.querySelector('.hero-copy')).toBeNull();
    expect(fixture.nativeElement.querySelector('.hero-banner--authenticated')).not.toBeNull();
    expect(heroText).not.toContain('Bienvenida, Lucía Pérez');
    expect(heroText).not.toContain('Ir a mi perfil');
    expect(heroText).not.toContain('Ver reservas');
    expect(heroText).toContain('Entrenamientos con foco y continuidad');
    expect(text).toContain('Ver palmarés');
    expect(text).toContain('Área de socios');
    expect(text).not.toContain('Cursos de iniciación');
    expect(text).not.toContain('Secciones activas');
  });
});
