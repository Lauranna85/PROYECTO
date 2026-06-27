import { HttpErrorResponse } from '@angular/common/http';

interface ErrorResolutionOptions {
  fallback: string;
  offlineMessage?: string;
}

export function formatDate(value: string | null, fallback = 'Not provided'): string {
  if (!value) {
    return fallback;
  }

  return new Intl.DateTimeFormat('en-US', {
    year: 'numeric',
    month: 'short',
    day: 'numeric'
  }).format(new Date(`${value}T00:00:00`));
}

export function formatDateTime(value: string | null, fallback = 'Not provided'): string {
  if (!value) {
    return fallback;
  }

  return new Intl.DateTimeFormat('en-US', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit'
  }).format(new Date(value));
}

export function formatEnum(value: string | null, fallback = 'Not provided'): string {
  if (!value) {
    return fallback;
  }

  return value
    .toLowerCase()
    .split('_')
    .map((segment) => segment.charAt(0).toUpperCase() + segment.slice(1))
    .join(' ');
}

export function resolveErrorMessage(error: unknown, options: ErrorResolutionOptions): string {
  if (error instanceof HttpErrorResponse) {
    const apiError = error.error as { message?: string } | null;

    if (apiError?.message) {
      return apiError.message;
    }

    if (error.status === 0) {
      return options.offlineMessage ?? 'Unable to reach the backend right now.';
    }
  }

  return options.fallback;
}

export function toIsoDate(date: Date): string {
  const offsetDate = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
  return offsetDate.toISOString().slice(0, 10);
}
