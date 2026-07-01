const ADMIN_ROLE = 'ROLE_ADMIN';
const MONITOR_ROLE = 'ROLE_MONITOR';
const STUDENT_ROLE = 'ROLE_STUDENT';

type MemberRoles = readonly string[] | null | undefined;

export function resolveDefaultRouteForRoles(roles: MemberRoles): string {
  return isAdminRole(roles) ? '/admin' : '/';
}

export function isAdminRole(roles: MemberRoles): boolean {
  return roles?.includes(ADMIN_ROLE) ?? false;
}

export function isMonitorOrAdminRole(roles: MemberRoles): boolean {
  return isAdminRole(roles) || (roles?.includes(MONITOR_ROLE) ?? false);
}

export function isStudentRole(roles: MemberRoles): boolean {
  return roles?.includes(STUDENT_ROLE) ?? false;
}

export function filterAdminOnlyItems<T extends { requiresAdmin?: boolean }>(items: readonly T[], roles: MemberRoles): T[] {
  const isAdmin = isAdminRole(roles);
  return items.filter((item) => !item.requiresAdmin || isAdmin);
}
