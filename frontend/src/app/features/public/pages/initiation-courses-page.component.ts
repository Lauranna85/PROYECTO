import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-initiation-courses-page',
  imports: [RouterLink],
  templateUrl: './initiation-courses-page.component.html',
  styleUrl: './initiation-courses-page.component.scss'
})
export class InitiationCoursesPageComponent {
  protected readonly currentYear = new Date().getFullYear();
  protected readonly paymentPlatformUrl = 'https://evento.addon-sport.com/';
}
