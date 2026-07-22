import { Component } from '@angular/core';

@Component({
  selector: 'app-initiation-courses-page',
  templateUrl: './initiation-courses-page.component.html',
  styleUrl: './initiation-courses-page.component.scss'
})
export class InitiationCoursesPageComponent {
  protected readonly currentYear = new Date().getFullYear();
  protected readonly paymentPlatformUrl = 'https://evento.addon-sport.com/';
}
