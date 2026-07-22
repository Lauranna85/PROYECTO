import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AuthStateService } from '../../../core/auth/auth-state.service';
import { dashboardCards } from '../../../core/layout/app-route-metadata';
import { filterAdminOnlyItems } from '../../../shared/utils/role-policies';

@Component({
  selector: 'app-home-page',
  imports: [RouterLink],
  templateUrl: './home-page.component.html',
  styleUrl: './home-page.component.scss'
})
export class HomePageComponent {
  private readonly authState = inject(AuthStateService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly scopeCards = computed(() =>
    filterAdminOnlyItems(
      dashboardCards.filter((card) => !AUTH_CARD_ROUTES.has(card.route)),
      this.authState.member()?.roles
    )
  );
  protected readonly isAuthenticated = this.authState.isAuthenticated;
  protected readonly activeHeroIndex = signal(0);
  protected readonly heroSlides: HeroSlide[] = HERO_SLIDES;
  protected readonly activeHeroSlide = computed(() => this.heroSlides[this.activeHeroIndex()]);
  protected readonly heroTitle = 'Tiro con arco, formación y vida de club en un mismo lugar';
  protected readonly heroDescription =
    'Descubrí entrenamientos, cursos de iniciación y todo lo necesario para sumarte a la comunidad del club.';
  protected readonly heroActions: readonly HeroAction[] = [
    {
      label: 'Cursos de iniciación',
      route: INITIATION_COURSES_ROUTE,
      tone: 'primary' as const
    },
    { label: 'Acceso de socios', route: '/login', tone: 'secondary' as const }
  ];
  protected readonly spotlightCards = computed(() => this.scopeCards().map((card) => ({ ...card, theme: resolveCardTheme(card.route) })));

  constructor() {
    const intervalId = globalThis.setInterval(() => {
      this.activeHeroIndex.update((currentIndex) => (currentIndex + 1) % this.heroSlides.length);
    }, 5000);

    this.destroyRef.onDestroy(() => globalThis.clearInterval(intervalId));
  }

  protected selectHeroSlide(index: number): void {
    this.activeHeroIndex.set(index);
  }
}

interface HeroSlide {
  eyebrow: string;
  title: string;
  description: string;
  accent: string;
  imageUrl: string;
  imageAlt: string;
  metrics: [string, string, string];
}

interface HeroAction {
  label: string;
  tone: 'primary' | 'secondary';
  route?: string;
}

const AUTH_CARD_ROUTES = new Set(['/login', '/register']);
const INITIATION_COURSES_ROUTE = '/cursos-iniciacion';

const HERO_SLIDES: HeroSlide[] = [
  {
    eyebrow: 'Jornada de entrenamiento',
    title: 'Entrenamientos con foco y continuidad',
    description: 'Una portada directa para llegar a reservas, clases y seguimiento deportivo sin desvíos.',
    accent: 'gold',
    imageUrl: 'https://www.worldarchery.sport/sites/default/files/styles/full_desktop/public/2026-04/DA6_7856.jpg.webp',
    imageAlt: 'Arqueros entrenando en una línea de tiro',
    metrics: ['Turnos del día', 'Línea de tiro', 'Preparación técnica']
  },
  {
    eyebrow: 'Vida de club',
    title: 'Vida de club con una navegación más limpia',
    description: 'Las secciones principales quedan visibles con menos ruido y un recorrido más claro.',
    accent: 'blue',
    imageUrl: 'https://www.worldarchery.sport/sites/default/files/styles/header_desktop/public/2026-04/DA6_0136_2.jpg.webp',
    imageAlt: 'Arqueros caminando por el campo durante una jornada del club',
    metrics: ['Comunidad activa', 'Recorrido claro', 'Agenda del club']
  },
  {
    eyebrow: 'Calendario competitivo',
    title: 'Actividad deportiva con seguimiento para socios',
    description: 'La actividad competitiva y el seguimiento interno quedan disponibles dentro del área de socios.',
    accent: 'crimson',
    imageUrl: 'https://www.worldarchery.sport/sites/default/files/styles/full_desktop/public/2026-06/Group%202_5.jpg.webp',
    imageAlt: 'Competencia de tiro con arco en curso',
    metrics: ['Temporada abierta', 'Resultados', 'Seguimiento continuo']
  }
];

const CARD_THEME_BY_ROUTE: Record<string, 'gold' | 'blue' | 'green' | 'slate' | 'crimson' | 'violet'> = {
  '/reservations': 'gold',
  '/classes': 'blue',
  '/palmares': 'crimson',
  '/member/profile': 'green',
  '/admin': 'violet'
};

function resolveCardTheme(route: string): 'gold' | 'blue' | 'green' | 'slate' | 'crimson' | 'violet' {
  return CARD_THEME_BY_ROUTE[route] ?? 'slate';
}
