import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './register.component.html',
  styleUrl: './register.component.css'
})
export class RegisterComponent {
  private authService = inject(AuthService);
  private router = inject(Router);

  nome = '';
  cognome = '';
  email = '';
  password = '';
  confirmPassword = '';
  errorMessage = '';
  loading = false;

  onSubmit(): void {
    if (!this.nome || !this.cognome || !this.email || !this.password) {
      this.errorMessage = 'Compila tutti i campi obbligatori';
      return;
    }

    if (this.password.length < 6) {
      this.errorMessage = 'La password deve contenere almeno 6 caratteri';
      return;
    }

    if (this.password !== this.confirmPassword) {
      this.errorMessage = 'Le password non coincidono';
      return;
    }

    this.errorMessage = '';
    this.loading = true;

    this.authService.register({
      nome: this.nome,
      cognome: this.cognome,
      email: this.email,
      password: this.password,
      role: 'ROLE_GUEST'
    }).subscribe({
      next: () => {
        this.loading = false;
        this.router.navigate(['/rooms']);
      },
      error: (err) => {
        this.loading = false;
        this.errorMessage = err.error?.message || 'Errore durante la registrazione';
      }
    });
  }
}
