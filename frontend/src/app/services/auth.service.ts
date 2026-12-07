import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { CurrentUser } from '../models/auth.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private keycloak = new Keycloak({
    url: 'http://localhost:8180',
    realm: 'bb-manager',
    clientId: 'bb-manager-frontend'
  });
  private initialized = false;

  // Stato reattivo tramite Signal Angular
  readonly currentUser = signal<CurrentUser | null>(null);
  readonly isAuthenticated = computed(() => !!this.currentUser());
  readonly isAdmin = computed(() => this.currentUser()?.role === 'ROLE_ADMIN');
  readonly isGuest = computed(() => this.currentUser()?.role === 'ROLE_GUEST');

  /**
   * Inizializza Keycloak OIDC all'avvio dell'app Angular (PKCE S256 + check-sso).
   */
  async init(): Promise<void> {
    try {
      // Verifica rapida che Keycloak sia raggiungibile prima di fare redirect check-sso
      const ping = await fetch('http://localhost:8180/realms/bb-manager/.well-known/openid-configuration', {
        signal: AbortSignal.timeout(1500)
      });
      if (!ping.ok) {
        this.currentUser.set(null);
        return;
      }

      const authenticated = await this.keycloak.init({
        onLoad: 'check-sso',
        checkLoginIframe: false,
        pkceMethod: 'S256'
      });
      this.initialized = true;

      if (authenticated) {
        this.syncUserFromToken();
      } else {
        this.currentUser.set(null);
      }

      this.keycloak.onTokenExpired = () => {
        this.keycloak.updateToken(30).then((refreshed) => {
          if (refreshed) {
            this.syncUserFromToken();
          }
        }).catch(() => {
          this.currentUser.set(null);
        });
      };
    } catch (err) {
      console.error('Errore inizializzazione Keycloak:', err);
      this.currentUser.set(null);
    }
  }

  async login(): Promise<void> {
    if (!this.initialized) {
      await this.init();
    }
    if (!this.initialized) {
      alert('Keycloak (http://localhost:8180) non è avviato. Apri Docker Desktop ed esegui "docker compose up -d" per effettuare l\'accesso.');
      return;
    }
    this.keycloak.login({
      redirectUri: window.location.origin + '/rooms'
    });
  }

  async register(): Promise<void> {
    if (!this.initialized) {
      await this.init();
    }
    if (!this.initialized) {
      alert('Keycloak (http://localhost:8180) non è avviato. Apri Docker Desktop ed esegui "docker compose up -d" per registrarti.');
      return;
    }
    this.keycloak.register({
      redirectUri: window.location.origin + '/rooms'
    });
  }

  logout(): void {
    this.currentUser.set(null);
    this.keycloak.logout({
      redirectUri: window.location.origin + '/rooms'
    });
  }

  async ensureValidToken(): Promise<string | null> {
    if (!this.keycloak.authenticated) {
      return null;
    }
    try {
      await this.keycloak.updateToken(30);
      return this.keycloak.token ?? null;
    } catch {
      this.currentUser.set(null);
      return null;
    }
  }

  getToken(): string | null {
    return this.keycloak.token ?? null;
  }

  private syncUserFromToken(): void {
    const tokenParsed = this.keycloak.tokenParsed as Record<string, any> | undefined;
    if (!tokenParsed) {
      this.currentUser.set(null);
      return;
    }

    const roles: string[] = tokenParsed['realm_access']?.['roles'] ?? [];
    const isAdmin = roles.some((r) => r.toUpperCase() === 'ADMIN' || r.toUpperCase() === 'ROLE_ADMIN');

    const user: CurrentUser = {
      userId: 0, // Sincronizzato su PostgreSQL lato backend via JWT
      email: tokenParsed['email'] || tokenParsed['preferred_username'] || '',
      nome: tokenParsed['given_name'] || 'Utente',
      cognome: tokenParsed['family_name'] || '',
      role: isAdmin ? 'ROLE_ADMIN' : 'ROLE_GUEST'
    };

    this.currentUser.set(user);
  }
}
