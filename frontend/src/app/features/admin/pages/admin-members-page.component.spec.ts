import { TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { vi } from 'vitest';

import { AdminService } from '../../../core/admin/admin.service';
import { AdminMembersPageComponent } from './admin-members-page.component';

describe('AdminMembersPageComponent', () => {
  const listMembers = vi.fn();
  const updateMember = vi.fn();
  const disableMember = vi.fn();
  const consoleLog = vi.spyOn(console, 'log').mockImplementation(() => undefined);
  const consoleWarn = vi.spyOn(console, 'warn').mockImplementation(() => undefined);

  beforeEach(() => {
    listMembers.mockImplementation(async (query?: string, page = 0) => ({
      items: [{
        id: 7,
        firstName: query === 'LIC-7' ? 'Lucía' : 'Alice',
        lastName: query === 'LIC-7' ? 'Licencia' : 'Archer',
        email: 'alice@example.com',
        phone: '555-0101',
        birthDate: '2000-01-01',
        dni: '12345678A',
        licenseNumber: 'LIC-7',
        licenseExpiryDate: '2030-06-01',
        accountStatus: 'ACTIVE',
        memberType: 'STUDENT',
        bowType: null,
        bowCategory: null,
        competitionCategory: null,
        roles: ['ROLE_STUDENT']
      }],
      hasMore: page === 0
    }));

    updateMember.mockImplementation(async (memberId: number, request: Record<string, string>) => ({
      id: memberId,
      firstName: request['firstName'],
      lastName: request['lastName'],
      email: request['email'],
      phone: request['phone'],
      birthDate: request['birthDate'],
      dni: request['dni'],
      licenseNumber: request['licenseNumber'],
      licenseExpiryDate: request['licenseExpiryDate'],
      accountStatus: request['accountStatus'],
      memberType: request['memberType'],
      bowType: request['bowType'] ?? null,
      bowCategory: request['bowCategory'] ?? null,
      competitionCategory: request['competitionCategory'] ?? null,
      roles: ['ROLE_STUDENT']
    }));

    disableMember.mockResolvedValue({
      memberId: 7,
      accountStatus: 'DISABLED',
      message: 'Miembro deshabilitado y retirado del directorio activo correctamente.'
    });
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    vi.clearAllMocks();
  });

  const submitEvent = { preventDefault: vi.fn() };

  async function createComponent() {
    await TestBed.configureTestingModule({
      imports: [AdminMembersPageComponent],
      providers: [
        {
          provide: AdminService,
          useValue: { listMembers, updateMember, disableMember }
        }
      ]
    }).compileComponents();

    const fixture = TestBed.createComponent(AdminMembersPageComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('loads the first alphabetical directory page on initialization', async () => {
    const fixture = await createComponent();
    const submitButton = fixture.debugElement.query(By.css('button[type="submit"]')).nativeElement as HTMLButtonElement;

    await fixture.whenStable();
    fixture.detectChanges();

    expect(listMembers).toHaveBeenCalledWith('', 0);
    expect(submitButton.disabled).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Alice Archer');
  });

  it('submits the query to the backend and renders matching members', async () => {
    const fixture = await createComponent();

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('  LIC-7  ');
    fixture.detectChanges();

    const submitButton = fixture.debugElement.query(By.css('button[type="submit"]')).nativeElement as HTMLButtonElement;
    expect(submitButton.disabled).toBe(false);

    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listMembers).toHaveBeenCalledWith('LIC-7', 0);
    expect(consoleLog).toHaveBeenCalledWith('[AdminMembersPage] search triggered', expect.objectContaining({ normalizedQuery: 'LIC-7' }));
    expect(consoleLog).toHaveBeenCalledWith('[AdminMembersPage] request success', expect.objectContaining({ normalizedQuery: 'LIC-7', resultCount: 1 }));
    expect(fixture.nativeElement.textContent).toContain('Lucía Licencia');
    expect(fixture.nativeElement.textContent).not.toContain('Consulta aplicada');
  });

  it('collapses internal whitespace before sending combined name queries', async () => {
    const fixture = await createComponent();

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('Alice   Archer');
    fixture.detectChanges();

    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();

    expect(listMembers).toHaveBeenCalledWith('Alice Archer', 0);
  });

  it('blocks empty searches and keeps the backend untouched', async () => {
    const fixture = await createComponent();

    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listMembers).toHaveBeenCalledTimes(1);
    expect(consoleWarn).toHaveBeenCalledWith('[AdminMembersPage] search blocked because query is empty after normalization');
    expect(fixture.nativeElement.textContent).toContain('Introduce un nombre, apellido, correo o número de licencia');
  });

  it('accepts email-style identifiers used by admins in practice', async () => {
    const fixture = await createComponent();

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('monitor1');
    fixture.detectChanges();

    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();

    expect(listMembers).toHaveBeenCalledWith('monitor1', 0);
  });

  it('renders 20 distinct members, appends the remaining page, and hides the exhausted load-more button', async () => {
    const memberPage = (start: number, end: number) => Array.from({ length: end - start + 1 }, (_, offset) => {
      const id = start + offset;
      return {
        id,
        firstName: `Member ${id}`,
        lastName: 'Archer',
        email: `member-${id}@example.com`,
        phone: '555-0101',
        birthDate: '2000-01-01',
        dni: `DNI-${id}`,
        licenseNumber: `LIC-${id}`,
        licenseExpiryDate: '2030-06-01',
        accountStatus: 'ACTIVE',
        memberType: 'STUDENT',
        bowType: null,
        bowCategory: null,
        competitionCategory: null,
        roles: ['ROLE_STUDENT']
      };
    });
    listMembers.mockImplementation(async (_query?: string, page = 0) => page === 0
      ? { items: memberPage(1, 20), hasMore: true }
      : { items: memberPage(21, 21), hasMore: false });

    const fixture = await createComponent();
    await fixture.whenStable();
    fixture.detectChanges();

    const renderedInitialMembers = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLTableRowElement[];
    expect(renderedInitialMembers).toHaveLength(20);
    expect(new Set(renderedInitialMembers.map((row) => row.textContent?.match(/Member \d+/)?.[0])).size).toBe(20);

    const loadMoreButton = Array.from(fixture.nativeElement.querySelectorAll('button'))
      .find((button) => (button as HTMLButtonElement).textContent?.includes('Cargar 20 más')) as HTMLButtonElement | undefined;
    expect(loadMoreButton).toBeDefined();
    loadMoreButton!.click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listMembers).toHaveBeenCalledWith('', 1);
    const renderedAllMembers = Array.from(fixture.nativeElement.querySelectorAll('tbody tr')) as HTMLTableRowElement[];
    expect(renderedAllMembers).toHaveLength(21);
    expect(new Set(renderedAllMembers.map((row) => row.textContent?.match(/Member \d+/)?.[0])).size).toBe(21);
    expect(Array.from(fixture.nativeElement.querySelectorAll('button'))
      .some((button) => (button as HTMLButtonElement).textContent?.includes('Cargar 20 más'))).toBe(false);
  });

  it('deduplicates appended pages and replaces pagination state when a new search starts', async () => {
    const member = (id: number, firstName: string) => ({
      id,
      firstName,
      lastName: 'Archer',
      email: `${id}@example.com`,
      phone: '555-0101',
      birthDate: '2000-01-01',
      dni: `DNI-${id}`,
      licenseNumber: `LIC-${id}`,
      licenseExpiryDate: '2030-06-01',
      accountStatus: 'ACTIVE',
      memberType: 'STUDENT',
      bowType: null,
      bowCategory: null,
      competitionCategory: null,
      roles: ['ROLE_STUDENT']
    });
    listMembers.mockImplementation(async (query = '', page = 0) => {
      if (query === 'Lucía') {
        return { items: [member(9, 'Lucía')], hasMore: false };
      }

      return page === 0
        ? { items: [member(1, 'Alice'), member(2, 'Bruno')], hasMore: true }
        : { items: [member(2, 'Bruno'), member(3, 'Carla')], hasMore: true };
    });

    const fixture = await createComponent();
    await fixture.whenStable();
    fixture.detectChanges();

    const loadMoreButton = () => Array.from(fixture.nativeElement.querySelectorAll('button'))
      .find((button) => (button as HTMLButtonElement).textContent?.includes('Cargar 20 más')) as HTMLButtonElement | undefined;
    loadMoreButton()!.click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(listMembers).toHaveBeenCalledWith('', 1);
    expect(Array.from(fixture.nativeElement.querySelectorAll('tbody tr'))).toHaveLength(3);
    expect(fixture.nativeElement.textContent).toContain('Alice Archer');
    expect(fixture.nativeElement.textContent).toContain('Bruno Archer');
    expect(fixture.nativeElement.textContent).toContain('Carla Archer');

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('Lucía');
    fixture.detectChanges();
    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as {
      currentPage: () => number;
      hasMoreMembers: () => boolean;
    };
    expect(listMembers).toHaveBeenCalledWith('Lucía', 0);
    expect(component.currentPage()).toBe(0);
    expect(component.hasMoreMembers()).toBe(false);
    expect(fixture.nativeElement.textContent).toContain('Lucía Archer');
    expect(fixture.nativeElement.textContent).not.toContain('Alice Archer');
    expect(fixture.nativeElement.textContent).not.toContain('Bruno Archer');
    expect(fixture.nativeElement.textContent).not.toContain('Carla Archer');
    expect(loadMoreButton()).toBeUndefined();
  });

  it('opens the edit flow and persists member changes', async () => {
    const fixture = await createComponent();

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('Alice');
    fixture.detectChanges();
    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();
    fixture.detectChanges();

    (fixture.debugElement.query(By.css('.table-actions .secondary-button')).nativeElement as HTMLButtonElement).click();
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as { editForm: { patchValue: (value: object) => void } };
    component.editForm.patchValue({ firstName: 'Alicia', email: 'alicia@example.com' });
    fixture.detectChanges();

    fixture.debugElement.query(By.css('.edit-panel')).triggerEventHandler('ngSubmit');
    await fixture.whenStable();
    fixture.detectChanges();

    expect(updateMember).toHaveBeenCalledWith(7, expect.objectContaining({ firstName: 'Alicia', email: 'alicia@example.com' }));
    expect(fixture.nativeElement.textContent).toContain('El miembro se actualizó correctamente.');
  });

  it('limits the generic edit form to active and baja statuses', async () => {
    const fixture = await createComponent();

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('Alice');
    fixture.detectChanges();
    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();
    fixture.detectChanges();

    (fixture.debugElement.query(By.css('.table-actions .secondary-button')).nativeElement as HTMLButtonElement).click();
    fixture.detectChanges();

    const accountStatusOptions = Array.from(
      fixture.nativeElement.querySelectorAll('select[formcontrolname="accountStatus"] option')
    ).map((option) => (option as HTMLOptionElement).value);

    expect(accountStatusOptions).toEqual(['ACTIVE', 'DISABLED']);
    expect(fixture.nativeElement.textContent).toContain('Activo');
    expect(fixture.nativeElement.textContent).toContain('Baja');
    expect(fixture.nativeElement.textContent).not.toContain('Pendiente de aprobación');
    expect(fixture.nativeElement.textContent).not.toContain('Rechazado');
  });

  it('removes disabled members from the visible results after edit save', async () => {
    const fixture = await createComponent();

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('Alice');
    fixture.detectChanges();
    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();
    fixture.detectChanges();

    (fixture.debugElement.query(By.css('.table-actions .secondary-button')).nativeElement as HTMLButtonElement).click();
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as { editForm: { patchValue: (value: object) => void } };
    component.editForm.patchValue({ accountStatus: 'DISABLED' });
    fixture.detectChanges();

    fixture.debugElement.query(By.css('.edit-panel')).triggerEventHandler('ngSubmit');
    await fixture.whenStable();
    fixture.detectChanges();

    expect(updateMember).toHaveBeenCalledWith(7, expect.objectContaining({ accountStatus: 'DISABLED' }));
    expect(fixture.nativeElement.textContent).toContain('El miembro se actualizó correctamente.');
    expect(fixture.nativeElement.textContent).not.toContain('Alice Archer');
  });

  it('confirms and removes a member from the visible results', async () => {
    const confirmSpy = vi.spyOn(window, 'confirm').mockReturnValue(true);
    const fixture = await createComponent();

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('Alice');
    fixture.detectChanges();
    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();
    fixture.detectChanges();

    (fixture.debugElement.query(By.css('.danger-button')).nativeElement as HTMLButtonElement).click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(confirmSpy).toHaveBeenCalledWith('¿Quieres dar de baja a Alice Archer para retirarlo del directorio activo?');
    expect(disableMember).toHaveBeenCalledWith(7);
    expect(fixture.nativeElement.textContent).toContain('Miembro deshabilitado y retirado del directorio activo correctamente.');
    expect(fixture.nativeElement.textContent).not.toContain('Alice Archer');

    confirmSpy.mockRestore();
  });

  it('labels the admin action as baja instead of deletion', async () => {
    const fixture = await createComponent();

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('Alice');
    fixture.detectChanges();
    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Dar de baja');
    expect(fixture.nativeElement.textContent).not.toContain('Eliminar');
  });

  it('auto-fills non-recurve bow categories in the admin edit flow', async () => {
    const fixture = await createComponent();

    ((fixture.componentInstance as unknown) as { searchControl: { setValue: (value: string) => void } }).searchControl.setValue('Alice');
    fixture.detectChanges();
    fixture.debugElement.query(By.css('.search-panel')).triggerEventHandler('submit', submitEvent);
    await fixture.whenStable();
    fixture.detectChanges();

    (fixture.debugElement.query(By.css('.table-actions .secondary-button')).nativeElement as HTMLButtonElement).click();
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as { editForm: { patchValue: (value: object) => void; controls: { bowCategory: { value: string } } } };
    component.editForm.patchValue({ bowType: 'TRADITIONAL', bowCategory: '' });
    fixture.detectChanges();

    expect(component.editForm.controls.bowCategory.value).toBe('TRADITIONAL');
    expect(fixture.nativeElement.textContent).not.toContain('Categoría de arco');

    component.editForm.patchValue({ bowType: 'RECURVE', bowCategory: 'COMPOUND' });
    fixture.detectChanges();

    const options = Array.from(fixture.nativeElement.querySelectorAll('select[formcontrolname="bowCategory"] option')).map(
      (option) => (option as HTMLOptionElement).value
    );

    expect(component.editForm.controls.bowCategory.value).toBe('');
    expect(options).toEqual(['', 'OLYMPIC', 'BAREBOW']);
  });
});
