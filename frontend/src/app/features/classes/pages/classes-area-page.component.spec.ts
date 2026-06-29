import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { ClassesAreaPageComponent } from './classes-area-page.component';

describe('ClassesAreaPageComponent', () => {
  afterEach(() => {
    TestBed.resetTestingModule();
  });

  it('shows classes secondary navigation for monitor roles', async () => {
    await configureTestingModule(['ROLE_MONITOR']);

    const fixture = TestBed.createComponent(ClassesAreaPageComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Ver clases');
    expect(fixture.nativeElement.textContent).toContain('Crear clase');
    expect(fixture.nativeElement.querySelector('nav')).not.toBeNull();
  });

  it('hides classes secondary navigation for students', async () => {
    await configureTestingModule(['ROLE_STUDENT']);

    const fixture = TestBed.createComponent(ClassesAreaPageComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).not.toContain('Crear clase');
    expect(fixture.nativeElement.querySelector('nav')).toBeNull();
  });

  async function configureTestingModule(roles: string[]): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [ClassesAreaPageComponent],
      providers: [
        provideRouter([]),
        {
          provide: AuthStateService,
          useValue: {
            member: () => ({
              roles
            })
          }
        }
      ]
    }).compileComponents();
  }
});
