import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule],
  template: `<div class="auth-container"><div class="auth-card"><h2>Reindirizzamento a Keycloak...</h2><button class="btn btn-primary" (click)="authService.register()">Registrati con Keycloak</button></div></div>`,
  styleUrl: './register.component.css'
})
export class RegisterComponent implements OnInit {
  authService = inject(AuthService);

  ngOnInit(): void {
    this.authService.register();
  }
}
