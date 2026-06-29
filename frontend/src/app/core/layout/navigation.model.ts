export interface NavigationItem {
  label: string;
  route: string;
  description: string;
  iconKey?: string;
  exact?: boolean;
  requiresAdmin?: boolean;
}

export interface DashboardCard {
  eyebrow: string;
  title: string;
  description: string;
  route: string;
  actionLabel: string;
  requiresAdmin?: boolean;
}
