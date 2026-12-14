import { HttpErrorResponse } from '@angular/common/http';

interface ErrorResolutionOptions {
  fallback: string;
  offlineMessage?: string;
}

const ENUM_TRANSLATIONS: Record<string, string> = {
  ACTIVE: 'Activo',
  INACTIVE: 'Inactivo',
  PENDING: 'Pendiente',
  PENDING_APPROVAL: 'Pendiente de aprobación',
  APPROVED: 'Aprobado',
  REJECTED: 'Rechazado',
  CANCELLED: 'Cancelado',
  CLOSED: 'Cerrado',
  PUBLISHED: 'Publicado',
  RUNNING: 'En curso',
  SUCCEEDED: 'Sincronizado',
  FAILED: 'Fallido',
  REQUESTED: 'Solicitado',
  CONFIRMED: 'Confirmado',
  RESERVED: 'Reservado',
  MORNING: 'Mañana',
  AFTERNOON: 'Tarde',
  STUDENT: 'Alumno',
  MONITOR: 'Monitor',
  ADMIN: 'Administrador',
  RECURVE: 'Recurvo',
  TRADITIONAL: 'Tradicional',
  COMPOUND: 'Compuesto',
  OLYMPIC: 'Olímpico',
  BAREBOW: 'Arco desnudo',
  CADET: 'Cadete / U18',
  U15: 'U15',
  U18: 'Cadete / U18',
  U21: 'Júnior / U21',
  SENIOR: 'Sénior',
  VETERAN_OVER_50: 'Veterano / 50+',
  NOVICE: 'No informada',
  DISABLED: 'No informada',
  TARGET: 'Precisión',
  THREE_D: '3D',
  INDOOR: 'Sala',
  OUTDOOR: 'Aire libre',
  MANUAL: 'Manual',
  STUDENT_REQUEST: 'Solicitud de alumno',
  MONITOR_DIRECT: 'Creada por monitor',
  ADMIN_DIRECT: 'Creada por administrador',
  IMPORTED: 'Importado'
};

export function formatDate(value: string | null, fallback = 'No informado'): string {
  if (!value) {
    return fallback;
  }

  return new Intl.DateTimeFormat('es-ES', {
    year: 'numeric',
    month: 'short',
    day: 'numeric'
  }).format(new Date(`${value}T00:00:00`));
}

export function formatDateTime(value: string | null, fallback = 'No informado'): string {
  if (!value) {
    return fallback;
  }

  return new Intl.DateTimeFormat('es-ES', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(value));
}

export function formatEnum(value: string | null, fallback = 'No informado'): string {
  if (!value) {
    return fallback;
  }

  const translatedValue = ENUM_TRANSLATIONS[value];

  if (translatedValue) {
    return translatedValue;
  }

  return value
    .toLowerCase()
    .split('_')
    .map((segment) => segment.charAt(0).toUpperCase() + segment.slice(1))
    .join(' ');
}

export function formatAccountStatus(value: string | null, fallback = 'No informado'): string {
  if (value === 'DISABLED') {
    return 'Baja';
  }

  return formatEnum(value, fallback);
}

export function resolveErrorMessage(error: unknown, options: ErrorResolutionOptions): string {
  if (error instanceof HttpErrorResponse) {
    const apiError = error.error as { message?: string } | null;

    if (apiError?.message) {
      return apiError.message;
    }

    if (error.status === 0) {
      return options.offlineMessage ?? 'No es posible conectar con el servidor en este momento.';
    }
  }

  return options.fallback;
}

export function toIsoDate(date: Date): string {
  const offsetDate = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
  return offsetDate.toISOString().slice(0, 10);
}
