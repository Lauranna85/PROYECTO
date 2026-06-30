export interface NavigationItem {
  label: string;
  route: string;
  description: string;
  iconKey?: string;
  exact?: boolean;
  requiresAuthentication?: boolean;
  requiresAdmin?: boolean;
  requiresPrivileged?: boolean;
  children?: readonly NavigationItem[];
}

export interface DashboardCard {
  eyebrow: string;
  title: string;
  description: string;
  route: string;
  actionLabel: string;
  requiresAdmin?: boolean;
}
