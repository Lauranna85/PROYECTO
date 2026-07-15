import { dashboardCards, primaryNavigationItems, routes, shellChildRoutes } from './app-route-metadata';

describe('app route metadata', () => {
  it('keeps primary navigation aligned with shell child routes', () => {
    const shellPaths = new Set(collectRoutePaths(shellChildRoutes));

    expect(primaryNavigationItems.length).toBeGreaterThan(0);

    for (const item of flattenNavigationItems(primaryNavigationItems)) {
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

  it('keeps the member palmares metadata separate from admin management', () => {
    const palmaresNavigation = primaryNavigationItems.find((item) => item.route === '/palmares');
    const palmaresCard = dashboardCards.find((card) => card.route === '/palmares');
    const adminPalmaresRoute = shellChildRoutes.find((route) => route.path === 'admin/palmares');

    expect(palmaresNavigation?.description).toBe('Circuito deportivo, resultados y avisos vinculados al palmarés del club.');
    expect(palmaresCard?.description).toBe('Seguimiento del palmarés deportivo, resultados publicados y participación.');
    expect(adminPalmaresRoute).toBeUndefined();
  });

  it('registers fata rankings as a public navigation route', () => {
    const fataNavigation = primaryNavigationItems.find((item) => item.route === '/clasificaciones-fata');
    const fataCard = dashboardCards.find((card) => card.route === '/clasificaciones-fata');
    const fataRoute = shellChildRoutes.find((route) => route.path === 'clasificaciones-fata');

    expect(fataRoute?.canActivate).toBeUndefined();
    expect(fataNavigation?.label).toBe('Clasificaciones FATA');
    expect(fataNavigation?.description).toBe('Clasificaciones FATA visibles desde la web pública del club.');
    expect(fataNavigation?.requiresAuthentication).toBe(false);
    expect(fataCard?.actionLabel).toBe('Ver clasificaciones FATA');
  });

  it('registers a dedicated privileged classes creation route', () => {
    const classesRoute = shellChildRoutes.find((route) => route.path === 'classes');
    const createRoute = shellChildRoutes.find((route) => route.path === 'classes/create');

    expect(classesRoute).toBeDefined();
    expect(createRoute).toBeDefined();
    expect(createRoute?.canActivate?.length).toBe(1);
  });

  it('registers the dedicated admin fata route behind admin access', () => {
    const fataRoute = shellChildRoutes.find((route) => route.path === 'admin/fata');

    expect(fataRoute).toBeDefined();
    expect(fataRoute?.canActivate?.length).toBe(1);
  });

  it('registers the dedicated admin trainings route behind admin access', () => {
    const trainingsRoute = shellChildRoutes.find((route) => route.path === 'admin/trainings');

    expect(trainingsRoute).toBeDefined();
    expect(trainingsRoute?.canActivate?.length).toBe(1);
  });

  it('exposes training navigation with a privileged submenu', () => {
    const trainingNavigation = primaryNavigationItems.find((item) => item.route === '/classes');

    expect(trainingNavigation?.label).toBe('Entrenamiento');
    expect(trainingNavigation?.children?.map((child) => child.route)).toEqual(['/classes', '/classes/create']);
    expect(trainingNavigation?.children?.at(1)?.requiresPrivileged).toBe(true);
  });
});

function collectRoutePaths(routeDefinitions: readonly { path?: string; children?: typeof routes }[]): string[] {
  return routeDefinitions.flatMap((route) => {
    if (route.path === '**') {
      return [];
    }

    const currentPath = normalizePath(route.path);

    if (!route.children?.length) {
      return [currentPath];
    }

    return route.children.flatMap((childRoute) => {
      const childPath = joinPaths(currentPath, normalizePath(childRoute.path));

      if (!childRoute.children?.length) {
        return [childPath];
      }

      return [childPath, ...collectNestedRoutePaths(childRoute.children, childPath)];
    });
  });
}

function collectNestedRoutePaths(routeDefinitions: typeof routes, parentPath: string): string[] {
  return routeDefinitions.flatMap((route) => {
    const routePath = joinPaths(parentPath, normalizePath(route.path));

    if (!route.children?.length) {
      return [routePath];
    }

    return [routePath, ...collectNestedRoutePaths(route.children, routePath)];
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

function flattenNavigationItems(items: readonly (typeof primaryNavigationItems)[number][]): (typeof primaryNavigationItems)[number][] {
  return items.flatMap((item) => [item, ...(item.children ? flattenNavigationItems(item.children) : [])]);
}
