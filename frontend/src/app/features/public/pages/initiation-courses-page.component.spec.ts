import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { InitiationCoursesPageComponent } from './initiation-courses-page.component';

describe('InitiationCoursesPageComponent', () => {
  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('renders the public external registration flow', async () => {
    await TestBed.configureTestingModule({
      imports: [InitiationCoursesPageComponent],
      providers: [provideRouter([])]
    }).compileComponents();

    const fixture = TestBed.createComponent(InitiationCoursesPageComponent);
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    const text = element.textContent ?? '';
    const year = new Date().getFullYear().toString();
    const externalLinks = Array.from(element.querySelectorAll('a[href="https://evento.addon-sport.com/"]'));

    expect(text).toContain(`Inscripción pública ${year}`);
    expect(text).toContain('validación de DNI');
    expect(text).not.toContain('Acceso de socios');
    expect(text).not.toContain('Volver a la portada');
    expect(externalLinks).toHaveLength(1);
  });
});
