import { computed, Injectable, signal } from '@angular/core';

import { AuthSession, AuthTokens, MemberProfile } from './auth.models';
import { AuthStorageService } from './auth-storage.service';

@Injectable({ providedIn: 'root' })
export class AuthStateService {
  private readonly sessionSignal = signal<AuthSession | null>(null);
  private readonly initializedSignal = signal(false);

  readonly session = computed(() => this.sessionSignal());
  readonly initialized = computed(() => this.initializedSignal());
  readonly tokens = computed(() => this.sessionSignal()?.tokens ?? null);
  readonly member = computed(() => this.sessionSignal()?.member ?? null);
  readonly isAuthenticated = computed(() => this.tokens() !== null);
  readonly accessToken = computed(() => this.tokens()?.accessToken ?? null);
  readonly refreshToken = computed(() => this.tokens()?.refreshToken ?? null);

  constructor(private readonly storage: AuthStorageService) {}

  hydrate(): void {
    this.sessionSignal.set(this.storage.read());
    this.initializedSignal.set(true);
  }

  setTokens(tokens: AuthTokens): void {
    const nextSession: AuthSession = {
      tokens,
      member: this.member()
    };

    this.updateSession(nextSession);
  }

  setMember(member: MemberProfile): void {
    const currentSession = this.sessionSignal();

    if (!currentSession) {
      return;
    }

    this.updateSession({
      ...currentSession,
      member
    });
  }

  clear(): void {
    this.sessionSignal.set(null);
    this.storage.clear();
  }

  private updateSession(session: AuthSession): void {
    this.sessionSignal.set(session);
    this.storage.write(session);
  }
}
