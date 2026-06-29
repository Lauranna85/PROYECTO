import { dashboardCards, primaryNavigationItems, routes, shellChildRoutes } from './app-route-metadata';

describe('app route metadata', () => {
  it('keeps primary navigation aligned with shell child routes', () => {
    const shellPaths = new Set(shellChildRoutes.map((route) => normalizePath(route.path)));

    expect(primaryNavigationItems.length).toBeGreaterThan(0);

    for (const item of primaryNavigationItems) {
      expect(shellPaths.has(item.route)).toBe(true);
    }
  });

  it('keeps dashboard cards aligned with registered routes', () => {
    const routePaths = new Set(collectRoutePaths(routes));

    expect(dashboardCards.length).toBeGreaterThan(0);

    for (const card of dashboardCards) {
      expect(routePaths.has(card.route)).toBe(true);
      expect(card.actionLabel.length).toBeGreaterThan(0);
    }
  });

  it('keeps the member championships metadata separate from admin management', () => {
    const championshipsNavigation = primaryNavigationItems.find((item) => item.route === '/championships');
    const championshipsCard = dashboardCards.find((card) => card.route === '/championships');

    expect(championshipsNavigation?.description).toBe('Calendario competitivo, resultados y avisos del club.');
    expect(championshipsCard?.description).toBe('Seguimiento de competiciones, resultados publicados y participación.');
  });

  it('registers a dedicated privileged classes creation route', () => {
    const classesRoute = shellChildRoutes.find((route) => route.path === 'classes');
    const createRoute = classesRoute?.children?.find((route) => route.path === 'create');

    expect(classesRoute?.children?.some((route) => route.path === '')).toBe(true);
    expect(createRoute).toBeDefined();
    expect(createRoute?.canActivate?.length).toBe(1);
  });
});

function collectRoutePaths(routeDefinitions: typeof routes): string[] {
  return routeDefinitions.flatMap((route) => {
    if (route.path === '**') {
      return [];
    }

    const currentPath = normalizePath(route.path);

    if (!route.children?.length) {
      return [currentPath];
    }

    return route.children.map((childRoute) => joinPaths(currentPath, normalizePath(childRoute.path)));
  });
}

function normalizePath(path: string | undefined): string {
  return path ? `/${path}` : '/';
}

function joinPaths(parent: string, child: string): string {
  if (parent === '/') {
    return child;
  }

  return child === '/' ? parent : `${parent}${child}`;
}
