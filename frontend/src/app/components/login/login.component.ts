import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.css'
})
export class LoginComponent {
  private authService = inject(AuthService);
  private router = inject(Router);

  email = '';
  password = '';
  errorMessage = '';
  loading = false;

  onSubmit(): void {
    if (!this.email || !this.password) {
      this.errorMessage = 'Inserisci email e password';
      return;
    }

    this.errorMessage = '';
    this.loading = true;

    this.authService.login({ email: this.email, password: this.password }).subscribe({
      next: (response) => {
        this.loading = false;
        if (response.role === 'ROLE_ADMIN') {
          this.router.navigate(['/admin']);
        } else {
          this.router.navigate(['/rooms']);
        }
      },
      error: (err) => {
        this.loading = false;
        if (err.status === 0 || err.name === 'TimeoutError') {
          this.errorMessage = 'Impossibile contattare il server Backend sulla porta 8080. Assicurati che Spring Boot sia avviato e in esecuzione!';
        } else if (err.status === 401 || err.status === 403) {
          this.errorMessage = 'Email o password errati. Riprova.';
        } else {
          this.errorMessage = err.error?.message || 'Errore durante l\'autenticazione. Verifica i dati o lo stato del server.';
        }
      }
    });
  }

  // Helper per velocizzare i test all'esame
  setDemoUser(type: 'guest' | 'admin'): void {
    if (type === 'guest') {
      this.email = 'mario.rossi@email.com';
      this.password = 'password123';
    } else {
      this.email = 'admin@bbmanager.it';
      this.password = 'admin123';
    }
  }
}
