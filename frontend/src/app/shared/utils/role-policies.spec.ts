import {
  filterAdminOnlyItems,
  isAdminRole,
  isMonitorOrAdminRole,
  isStudentRole,
  resolveDefaultRouteForRoles
} from './role-policies';

describe('role policies', () => {
  it('treats admins as admin-only and privileged', () => {
    expect(isAdminRole(['ROLE_ADMIN'])).toBe(true);
    expect(isMonitorOrAdminRole(['ROLE_ADMIN'])).toBe(true);
    expect(isStudentRole(['ROLE_ADMIN'])).toBe(false);
  });

  it('treats monitors as privileged but not admin-only', () => {
    expect(isAdminRole(['ROLE_MONITOR'])).toBe(false);
    expect(isMonitorOrAdminRole(['ROLE_MONITOR'])).toBe(true);
    expect(isStudentRole(['ROLE_MONITOR'])).toBe(false);
  });

  it('treats students as student-only by default', () => {
    expect(isAdminRole(['ROLE_STUDENT'])).toBe(false);
    expect(isMonitorOrAdminRole(['ROLE_STUDENT'])).toBe(false);
    expect(isStudentRole(['ROLE_STUDENT'])).toBe(true);
  });

  it('returns false for missing roles', () => {
    expect(isAdminRole(undefined)).toBe(false);
    expect(isMonitorOrAdminRole(null)).toBe(false);
    expect(isStudentRole([])).toBe(false);
  });

  it('filters admin-only items for non-admin roles', () => {
    const items = [
      { label: 'Profile' },
      { label: 'Admin', requiresAdmin: true }
    ];

    expect(filterAdminOnlyItems(items, ['ROLE_STUDENT'])).toEqual([{ label: 'Profile' }]);
    expect(filterAdminOnlyItems(items, ['ROLE_ADMIN'])).toEqual(items);
  });

  it('resolves the admin dashboard as the default route for admins', () => {
    expect(resolveDefaultRouteForRoles(['ROLE_ADMIN'])).toBe('/admin');
    expect(resolveDefaultRouteForRoles(['ROLE_MONITOR'])).toBe('/');
    expect(resolveDefaultRouteForRoles(['ROLE_STUDENT'])).toBe('/');
    expect(resolveDefaultRouteForRoles(undefined)).toBe('/');
  });
});
